import { getAuthenticatedClient } from "@/lib/api/auth";
import { apiError, ok, parseJsonBody } from "@/lib/api/response";
import { syncSessionsSchema } from "@/lib/schemas/sessions";

export async function POST(request: Request) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const body = await parseJsonBody(request, syncSessionsSchema);
  if (!body.ok) {
    return body.response;
  }

  const sessionRows = body.data.sessions.map((session) => ({
    id: session.id,
    student_id: ctx.user.id,
    workout_id: session.workout_id ?? null,
    title: session.title,
    started_at: session.started_at,
    completed_at: session.completed_at ?? null,
    notes: session.notes ?? null,
    pain_flag: session.pain_flag ?? false,
    pain_note: session.pain_note ?? null,
  }));

  const { error: sessionsError } = await ctx.supabase
    .from("workout_sessions")
    .upsert(sessionRows, { onConflict: "id" });

  if (sessionsError) {
    if (sessionsError.code === "42501") {
      return apiError(403, "FORBIDDEN", "Você não tem permissão para salvar uma ou mais sessões.");
    }
    if (sessionsError.code === "23503") {
      return apiError(400, "INVALID_REFERENCE", "Um ou mais treinos referenciados não existem.");
    }
    return apiError(500, "SESSIONS_SYNC_FAILED", "Não foi possível sincronizar as sessões.");
  }

  const setRows = body.data.sessions.flatMap((session) =>
    session.sets.map((set) => ({
      id: set.id,
      session_id: session.id,
      exercise_id: set.exercise_id,
      set_number: set.set_number,
      load_kg: set.load_kg,
      reps: set.reps,
      rpe: set.rpe ?? null,
      notes: set.notes ?? null,
      performed_at: set.performed_at,
    }))
  );

  const { error: setsError } = await ctx.supabase
    .from("session_sets")
    .upsert(setRows, { onConflict: "id" });

  if (setsError) {
    if (setsError.code === "42501") {
      return apiError(403, "FORBIDDEN", "Você não tem permissão para salvar uma ou mais séries.");
    }
    if (setsError.code === "23503") {
      return apiError(400, "INVALID_EXERCISE", "Um ou mais exercícios informados não existem.");
    }
    return apiError(500, "SETS_SYNC_FAILED", "Não foi possível sincronizar as séries.");
  }

  return ok({ synced_ids: body.data.sessions.map((session) => session.id) });
}
