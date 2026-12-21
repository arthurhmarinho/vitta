import { createClient as createSupabaseClient, type SupabaseClient, type User } from "@supabase/supabase-js";
import type { NextResponse } from "next/server";
import { apiError, type ApiFailure } from "@/lib/api/response";
import { getSupabaseEnv } from "@/lib/env";
import { createClient as createServerSupabaseClient } from "@/lib/supabase/server";
import type { Database } from "@/lib/supabase/types";

export type AuthenticatedContext = {
  supabase: SupabaseClient<Database>;
  user: User;
};

function extractBearerToken(request: Request): string | null {
  const header = request.headers.get("authorization");
  if (!header) return null;

  const match = header.match(/^Bearer\s+(.+)$/i);
  if (!match) return null;

  const token = match[1].trim();
  return token.length > 0 ? token : null;
}

export async function getAuthenticatedClient(
  request: Request
): Promise<AuthenticatedContext | null> {
  const token = extractBearerToken(request);

  if (token) {
    const { url, anonKey } = getSupabaseEnv();
    const supabase = createSupabaseClient<Database>(url, anonKey, {
      auth: {
        persistSession: false,
        autoRefreshToken: false,
      },
      global: {
        headers: {
          Authorization: `Bearer ${token}`,
        },
      },
    });

    const {
      data: { user },
      error,
    } = await supabase.auth.getUser(token);

    if (error || !user) {
      return null;
    }

    return { supabase, user };
  }

  const supabase = await createServerSupabaseClient();
  const {
    data: { user },
    error,
  } = await supabase.auth.getUser();

  if (error || !user) {
    return null;
  }

  return { supabase, user };
}

export async function requireCoach(
  ctx: AuthenticatedContext
): Promise<NextResponse<ApiFailure> | null> {
  const { data: profile, error } = await ctx.supabase
    .from("profiles")
    .select("role")
    .eq("id", ctx.user.id)
    .maybeSingle();

  if (error) {
    return apiError(500, "PROFILE_FETCH_FAILED", "Não foi possível verificar permissões.");
  }

  if (!profile || profile.role !== "coach") {
    return apiError(403, "FORBIDDEN", "Ação permitida apenas para coaches.");
  }

  return null;
}
