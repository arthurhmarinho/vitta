import { getAuthenticatedClient } from "@/lib/api/auth";
import { apiError, ok } from "@/lib/api/response";
import { listSessionsQuerySchema } from "@/lib/schemas/sessions";
import type { SessionSetRow, WorkoutSessionRow } from "@/lib/supabase/types";

type SessionWithOptionalSets = WorkoutSessionRow & {
  sets?: SessionSetRow[];
};

export async function GET(request: Request) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const url = new URL(request.url);
  const parsedQuery = listSessionsQuerySchema.safeParse({
    limit: url.searchParams.get("limit") ?? undefined,
    student_id: url.searchParams.get("student_id") ?? undefined,
    include_sets: url.searchParams.get("include_sets") ?? undefined,
  });

  if (!parsedQuery.success) {
    return apiError(
      400,
      "VALIDATION_ERROR",
      "Parâmetros de consulta inválidos.",
      parsedQuery.error.flatten().fieldErrors
    );
  }

  const { limit, student_id: studentId, include_sets: includeSets } = parsedQuery.data;

  let query = ctx.supabase
    .from("workout_sessions")
    .select(
      "id, student_id, workout_id, title, started_at, completed_at, notes, pain_flag, pain_note, created_at, updated_at"
    )
    .order("started_at", { ascending: false })
    .limit(limit);

  if (studentId) {
    query = query.eq("student_id", studentId);
  }

  const { data: sessions, error } = await query;
  if (error) {
    return apiError(500, "SESSIONS_FETCH_FAILED", "Não foi possível carregar as sessões.");
  }

  const rows: WorkoutSessionRow[] = sessions ?? [];
  if (!includeSets || rows.length === 0) {
    return ok({ sessions: rows });
  }

  const sessionIds = rows.map((session) => session.id);
  const { data: sets, error: setsError } = await ctx.supabase
    .from("session_sets")
    .select(
      "id, session_id, exercise_id, set_number, load_kg, reps, rpe, notes, performed_at, created_at, updated_at"
    )
    .in("session_id", sessionIds)
    .order("set_number", { ascending: true });

  if (setsError) {
    return apiError(500, "SETS_FETCH_FAILED", "Não foi possível carregar as séries das sessões.");
  }

  const setsBySession = new Map<string, SessionSetRow[]>();
  for (const set of sets ?? []) {
    const list = setsBySession.get(set.session_id) ?? [];
    list.push(set);
    setsBySession.set(set.session_id, list);
  }

  const hydrated: SessionWithOptionalSets[] = rows.map((session) => ({
    ...session,
    sets: setsBySession.get(session.id) ?? [],
  }));

  return ok({ sessions: hydrated });
}
