import { getAuthenticatedClient } from "@/lib/api/auth";
import { loadActiveCoach, type CoachSummary } from "@/lib/api/coach";
import { apiError, ok, parseJsonBody } from "@/lib/api/response";
import { updateProfileSchema } from "@/lib/schemas/auth";

export async function GET(request: Request) {
  const ctx = await getAuthenticatedClient(request);

  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const { data: profile, error } = await ctx.supabase
    .from("profiles")
    .select("id, role, full_name, handle, avatar_url, created_at, updated_at")
    .eq("id", ctx.user.id)
    .maybeSingle();

  if (error) {
    return apiError(500, "PROFILE_FETCH_FAILED", "Não foi possível carregar o perfil.");
  }

  if (!profile) {
    return apiError(404, "PROFILE_NOT_FOUND", "Perfil não encontrado.");
  }

  let weeklyGoal: number | null = null;
  let coach: CoachSummary | null = null;
  if (profile.role === "student") {
    const link = await loadActiveCoach(ctx.supabase, ctx.user.id);

    // Erro não vira null: o app trataria como "sem coach" e apagaria a meta salva.
    if (link.error) {
      return apiError(500, "LINK_FETCH_FAILED", "Não foi possível carregar o vínculo.");
    }
    weeklyGoal = link.weeklyGoal;
    coach = link.coach;
  }

  return ok({
    user: {
      id: ctx.user.id,
      email: ctx.user.email ?? null,
    },
    profile,
    weekly_goal: weeklyGoal,
    coach,
  });
}

export async function PATCH(request: Request) {
  const ctx = await getAuthenticatedClient(request);

  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const body = await parseJsonBody(request, updateProfileSchema);
  if (!body.ok) {
    return body.response;
  }

  const updates: {
    full_name?: string;
    handle?: string | null;
    avatar_url?: string | null;
  } = {};
  if (body.data.full_name !== undefined) {
    updates.full_name = body.data.full_name;
  }
  if (body.data.handle !== undefined) {
    updates.handle = body.data.handle;
  }
  if (body.data.avatar_url !== undefined) {
    updates.avatar_url = body.data.avatar_url;
  }

  const { data: profile, error } = await ctx.supabase
    .from("profiles")
    .update(updates)
    .eq("id", ctx.user.id)
    .select("id, role, full_name, handle, avatar_url, created_at, updated_at")
    .maybeSingle();

  if (error) {
    if (error.code === "23505") {
      return apiError(409, "HANDLE_TAKEN", "Este handle já está em uso.");
    }
    return apiError(500, "PROFILE_UPDATE_FAILED", "Não foi possível atualizar o perfil.");
  }

  if (!profile) {
    return apiError(404, "PROFILE_NOT_FOUND", "Perfil não encontrado.");
  }

  return ok({ profile });
}
