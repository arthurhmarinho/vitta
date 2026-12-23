import type { NextResponse } from "next/server";
import type { AuthenticatedContext } from "@/lib/api/auth";
import { apiError, type ApiFailure } from "@/lib/api/response";
import type { CatalogExercise } from "@/lib/import/match-exercise";

/** Aluno importa para si; coach, só para aluno ativo da turma. */
export async function resolveImportStudent(
  ctx: AuthenticatedContext,
  requested?: string
): Promise<{ response: NextResponse<ApiFailure> } | { studentId: string; isCoach: boolean }> {
  const { data: profile, error } = await ctx.supabase
    .from("profiles")
    .select("role")
    .eq("id", ctx.user.id)
    .maybeSingle();
  if (error) {
    return { response: apiError(500, "PROFILE_FETCH_FAILED", "Não foi possível carregar o perfil.") };
  }

  if (profile?.role !== "coach") {
    if (requested && requested !== ctx.user.id) {
      return { response: apiError(403, "FORBIDDEN", "Alunos só podem importar os próprios treinos.") };
    }
    return { studentId: ctx.user.id, isCoach: false };
  }

  if (!requested) {
    return { response: apiError(400, "MISSING_STUDENT_ID", "Informe student_id para importar.") };
  }
  const { data: link, error: linkError } = await ctx.supabase
    .from("coach_students")
    .select("status")
    .eq("coach_id", ctx.user.id)
    .eq("student_id", requested)
    .eq("status", "active")
    .maybeSingle();
  if (linkError) {
    return { response: apiError(500, "LINK_FETCH_FAILED", "Não foi possível validar o vínculo.") };
  }
  if (!link) {
    return { response: apiError(403, "STUDENT_NOT_LINKED", "Este aluno não está vinculado à sua turma.") };
  }
  return { studentId: requested, isCoach: true };
}

/**
 * Catálogo em ordem de prioridade (em nomes iguais vence o primeiro):
 * usados nos treinos ativos do aluno, depois com dono, depois globais.
 */
export async function loadImportCatalog(ctx: AuthenticatedContext, studentId: string, isCoach: boolean) {
  let exercisesQuery = ctx.supabase.from("exercises").select("id, coach_id, name, muscle_group");
  if (isCoach) {
    // O RLS também mostra ao coach os exercícios dos outros alunos.
    exercisesQuery = exercisesQuery.or(
      `coach_id.is.null,coach_id.eq.${ctx.user.id},coach_id.eq.${studentId}`
    );
  }
  const [exercises, workouts] = await Promise.all([
    exercisesQuery.order("name", { ascending: true }),
    ctx.supabase.from("workouts").select("id, title").eq("student_id", studentId).eq("is_active", true),
  ]);
  if (exercises.error || workouts.error) return null;

  const active = workouts.data ?? [];
  const used = new Set<string>();
  if (active.length > 0) {
    const { data, error } = await ctx.supabase
      .from("workout_exercises")
      .select("exercise_id")
      .in("workout_id", active.map((workout) => workout.id));
    if (error) return null;
    for (const row of data ?? []) used.add(row.exercise_id);
  }

  const rank = (row: { id: string; coach_id: string | null }) =>
    used.has(row.id) ? 0 : row.coach_id ? 1 : 2;
  const catalog: CatalogExercise[] = [...(exercises.data ?? [])]
    .sort((a, b) => rank(a) - rank(b))
    .map(({ id, name, muscle_group }) => ({ id, name, muscle_group }));
  return { catalog, workouts: active };
}

export function saoPauloDate(date: Date): string {
  return new Intl.DateTimeFormat("en-CA", { timeZone: "America/Sao_Paulo" }).format(date);
}
