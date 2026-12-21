import { getAuthenticatedClient, requireCoach } from "@/lib/api/auth";
import { generateInviteCode } from "@/lib/api/invite-code";
import { apiError, created, ok, parseJsonBody } from "@/lib/api/response";
import { createInviteSchema } from "@/lib/schemas/invites";

const MAX_CODE_ATTEMPTS = 3;

export async function GET(request: Request) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const forbidden = await requireCoach(ctx);
  if (forbidden) return forbidden;

  const { data: invites, error } = await ctx.supabase
    .from("coach_invites")
    .select("id, coach_id, code, expires_at, max_uses, uses_count, created_at")
    .eq("coach_id", ctx.user.id)
    .order("created_at", { ascending: false });

  if (error) {
    return apiError(500, "INVITES_FETCH_FAILED", "Não foi possível carregar os convites.");
  }

  return ok({ invites: invites ?? [] });
}

export async function POST(request: Request) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const forbidden = await requireCoach(ctx);
  if (forbidden) return forbidden;

  const body = await parseJsonBody(request, createInviteSchema);
  if (!body.ok) {
    return body.response;
  }

  const expiresAt = new Date(
    Date.now() + body.data.expires_in_days * 24 * 60 * 60 * 1000
  ).toISOString();

  for (let attempt = 0; attempt < MAX_CODE_ATTEMPTS; attempt += 1) {
    const code = generateInviteCode(8);
    const { data: invite, error } = await ctx.supabase
      .from("coach_invites")
      .insert({
        coach_id: ctx.user.id,
        code,
        expires_at: expiresAt,
        max_uses: body.data.max_uses,
      })
      .select("id, coach_id, code, expires_at, max_uses, uses_count, created_at")
      .single();

    if (!error && invite) {
      return created({ invite });
    }

    if (error?.code !== "23505") {
      return apiError(500, "INVITE_CREATE_FAILED", "Não foi possível criar o convite.");
    }
  }

  return apiError(409, "INVITE_CODE_COLLISION", "Não foi possível gerar um código único. Tente novamente.");
}
