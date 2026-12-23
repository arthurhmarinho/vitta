import { getAuthenticatedClient } from "@/lib/api/auth";
import { apiError, ok } from "@/lib/api/response";
import { buildStudentProgress } from "@/lib/progress";
import { progressQuerySchema } from "@/lib/schemas/progress";
import type {
  ExerciseRow,
  SessionSetRow,
  WorkoutSessionRow,
} from "@/lib/supabase/types";

export async function GET(request: Request) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const url = new URL(request.url);
  const parsedQuery = progressQuerySchema.safeParse({
    student_id: url.searchParams.get("student_id") ?? undefined,
    weeks: url.searchParams.get("weeks") ?? undefined,
    exercise_id: url.searchParams.get("exercise_id") ?? undefined,
  });

  if (!parsedQuery.success) {
    return apiError(
      400,
      "VALIDATION_ERROR",
      "Parâmetros de consulta inválidos.",
      parsedQuery.error.flatten().fieldErrors
    );
  }

  const {
    student_id: requestedStudentId,
    weeks,
    exercise_id: exerciseIdFilter,
  } = parsedQuery.data;

  const { data: meProfile, error: meError } = await ctx.supabase
    .from("profiles")
    .select("id, role, full_name, handle, avatar_url")
    .eq("id", ctx.user.id)
    .maybeSingle();

  if (meError) {
    return apiError(500, "PROFILE_FETCH_FAILED", "Não foi possível carregar o perfil.");
  }

  const role = meProfile?.role ?? "student";
  let targetStudentId = ctx.user.id;
  let weeklyGoal = 4;

  if (role === "student") {
    if (requestedStudentId && requestedStudentId !== ctx.user.id) {
      return apiError(
        403,
        "FORBIDDEN",
        "Alunos só podem consultar o próprio progresso."
      );
    }

    const { data: link } = await ctx.supabase
      .from("coach_students")
      .select("weekly_goal")
      .eq("student_id", ctx.user.id)
      .eq("status", "active")
      .order("updated_at", { ascending: false })
      .limit(1)
      .maybeSingle();

    weeklyGoal = link?.weekly_goal ?? 4;
  } else {
    if (!requestedStudentId) {
      return apiError(
        400,
        "MISSING_STUDENT_ID",
        "Informe student_id para consultar o progresso do aluno."
      );
    }

    const { data: link, error: linkError } = await ctx.supabase
      .from("coach_students")
      .select("weekly_goal, status")
      .eq("coach_id", ctx.user.id)
      .eq("student_id", requestedStudentId)
      .eq("status", "active")
      .maybeSingle();

    if (linkError) {
      return apiError(500, "LINK_FETCH_FAILED", "Não foi possível validar o vínculo.");
    }

    if (!link) {
      return apiError(
        403,
        "STUDENT_NOT_LINKED",
        "Este aluno não está vinculado à sua turma."
      );
    }

    targetStudentId = requestedStudentId;
    weeklyGoal = link.weekly_goal;
  }

  const studentProfile =
    targetStudentId === ctx.user.id
      ? meProfile
      : (
          await ctx.supabase
            .from("profiles")
            .select("id, full_name, handle, avatar_url")
            .eq("id", targetStudentId)
            .maybeSingle()
        ).data;

  const sinceIso = new Date(Date.now() - weeks * 7 * 86_400_000).toISOString();

  const { data: sessions, error: sessionsError } = await ctx.supabase
    .from("workout_sessions")
    .select(
      "id, student_id, workout_id, title, started_at, completed_at, notes, pain_flag, pain_note, created_at, updated_at"
    )
    .eq("student_id", targetStudentId)
    .not("completed_at", "is", null)
    .gte("started_at", sinceIso)
    .order("started_at", { ascending: true });

  if (sessionsError) {
    return apiError(500, "SESSIONS_FETCH_FAILED", "Não foi possível carregar as sessões.");
  }

  const sessionRows: WorkoutSessionRow[] = sessions ?? [];
  let setRows: SessionSetRow[] = [];
  let exerciseRows: Pick<ExerciseRow, "id" | "name" | "muscle_group">[] = [];

  if (sessionRows.length > 0) {
    const sessionIds = sessionRows.map((s) => s.id);
    let setsQuery = ctx.supabase
      .from("session_sets")
      .select(
        "id, session_id, exercise_id, set_number, load_kg, reps, rpe, notes, performed_at, created_at, updated_at"
      )
      .in("session_id", sessionIds)
      .order("set_number", { ascending: true });

    if (exerciseIdFilter) {
      setsQuery = setsQuery.eq("exercise_id", exerciseIdFilter);
    }

    const { data: sets, error: setsError } = await setsQuery;
    if (setsError) {
      return apiError(500, "SETS_FETCH_FAILED", "Não foi possível carregar as séries.");
    }

    setRows = sets ?? [];
    const exerciseIds = Array.from(new Set(setRows.map((s) => s.exercise_id)));

    if (exerciseIds.length > 0) {
      const { data: exercises, error: exercisesError } = await ctx.supabase
        .from("exercises")
        .select("id, name, muscle_group")
        .in("id", exerciseIds);

      if (exercisesError) {
        return apiError(
          500,
          "EXERCISES_FETCH_FAILED",
          "Não foi possível carregar os exercícios."
        );
      }

      exerciseRows = exercises ?? [];
    }
  }

  const progress = buildStudentProgress({
    student: {
      id: targetStudentId,
      full_name: studentProfile?.full_name?.trim() || "Aluno",
      handle: studentProfile?.handle ?? null,
      avatar_url: studentProfile?.avatar_url ?? null,
      weekly_goal: weeklyGoal,
    },
    weeks,
    sessions: sessionRows,
    sets: setRows,
    exercises: exerciseRows,
    exerciseIdFilter,
  });

  return ok(progress);
}
