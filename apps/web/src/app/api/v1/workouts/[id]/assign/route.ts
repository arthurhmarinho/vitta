import { getAuthenticatedClient, requireCoach } from "@/lib/api/auth";
import { apiError, created, parseJsonBody } from "@/lib/api/response";
import { hydrateWorkouts } from "@/lib/api/workouts";
import { uuidSchema } from "@/lib/schemas/common";
import { assignWorkoutSchema } from "@/lib/schemas/workouts";

type RouteContext = {
  params: Promise<{ id: string }>;
};

export async function POST(request: Request, context: RouteContext) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const forbidden = await requireCoach(ctx);
  if (forbidden) return forbidden;

  const { id } = await context.params;
  if (!uuidSchema.safeParse(id).success) {
    return apiError(400, "INVALID_ID", "ID de treino inválido.");
  }

  const body = await parseJsonBody(request, assignWorkoutSchema);
  if (!body.ok) {
    return body.response;
  }

  const { data: source, error: sourceError } = await ctx.supabase
    .from("workouts")
    .select("id, coach_id, title, coach_note, estimated_minutes, sort_order")
    .eq("id", id)
    .eq("coach_id", ctx.user.id)
    .maybeSingle();

  if (sourceError) {
    return apiError(500, "WORKOUT_FETCH_FAILED", "Não foi possível carregar o treino origem.");
  }

  if (!source) {
    return apiError(404, "WORKOUT_NOT_FOUND", "Treino origem não encontrado.");
  }

  const { data: sourceItems, error: itemsFetchError } = await ctx.supabase
    .from("workout_exercises")
    .select(
      "exercise_id, sort_order, target_sets, target_reps, target_load_kg, target_rpe, rest_seconds, notes"
    )
    .eq("workout_id", source.id)
    .order("sort_order", { ascending: true });

  if (itemsFetchError) {
    return apiError(500, "WORKOUT_EXERCISES_FETCH_FAILED", "Não foi possível carregar os exercícios do treino origem.");
  }

  const { data: cloned, error: cloneError } = await ctx.supabase
    .from("workouts")
    .insert({
      coach_id: ctx.user.id,
      student_id: body.data.student_id,
      title: body.data.title ?? source.title,
      coach_note:
        body.data.coach_note !== undefined ? body.data.coach_note : source.coach_note,
      estimated_minutes: source.estimated_minutes,
      sort_order: source.sort_order,
      is_active: true,
    })
    .select(
      "id, coach_id, student_id, title, coach_note, estimated_minutes, sort_order, is_active, created_at, updated_at"
    )
    .single();

  if (cloneError || !cloned) {
    if (cloneError?.code === "42501") {
      return apiError(403, "STUDENT_NOT_LINKED", "Aluno não está vinculado à sua turma.");
    }
    return apiError(500, "WORKOUT_ASSIGN_FAILED", "Não foi possível atribuir o treino.");
  }

  if (sourceItems && sourceItems.length > 0) {
    const clonedRows = sourceItems.map((item, index) => ({
      workout_id: cloned.id,
      exercise_id: item.exercise_id,
      sort_order: index,
      target_sets: item.target_sets,
      target_reps: item.target_reps,
      target_load_kg: item.target_load_kg,
      target_rpe: item.target_rpe,
      rest_seconds: item.rest_seconds,
      notes: item.notes,
    }));

    const { error: insertError } = await ctx.supabase
      .from("workout_exercises")
      .insert(clonedRows);

    if (insertError) {
      await ctx.supabase
        .from("workouts")
        .delete()
        .eq("id", cloned.id)
        .eq("coach_id", ctx.user.id);

      return apiError(500, "WORKOUT_ASSIGN_FAILED", "Não foi possível copiar os exercícios para o aluno.");
    }
  }

  const hydrated = await hydrateWorkouts(ctx.supabase, [cloned], {
    includeStudent: true,
  });

  if (hydrated.error || !hydrated.data || hydrated.data.length === 0) {
    return created({ workout: { ...cloned, exercises: [] } });
  }

  return created({ workout: hydrated.data[0] });
}
