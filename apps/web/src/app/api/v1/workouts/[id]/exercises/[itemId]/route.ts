import { getAuthenticatedClient, requireCoach } from "@/lib/api/auth";
import { apiError, ok, parseJsonBody } from "@/lib/api/response";
import { uuidSchema } from "@/lib/schemas/common";
import { updateWorkoutExerciseSchema } from "@/lib/schemas/workouts";

type RouteContext = {
  params: Promise<{ id: string; itemId: string }>;
};

/** Substitui os campos editáveis: omitido vira null (o Android não envia nulos). */
export async function PUT(request: Request, context: RouteContext) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const forbidden = await requireCoach(ctx);
  if (forbidden) return forbidden;

  const { id, itemId } = await context.params;
  if (!uuidSchema.safeParse(id).success || !uuidSchema.safeParse(itemId).success) {
    return apiError(400, "INVALID_ID", "ID inválido.");
  }

  const body = await parseJsonBody(request, updateWorkoutExerciseSchema);
  if (!body.ok) {
    return body.response;
  }

  // O RLS garante que o treino é do coach.
  const { data: exercise, error } = await ctx.supabase
    .from("workout_exercises")
    .update({
      target_sets: body.data.target_sets,
      target_reps: body.data.target_reps,
      target_load_kg: body.data.target_load_kg ?? null,
      target_rpe: body.data.target_rpe ?? null,
      rest_seconds: body.data.rest_seconds ?? null,
      notes: body.data.notes || null,
    })
    .eq("id", itemId)
    .eq("workout_id", id)
    .select(
      "id, workout_id, exercise_id, sort_order, target_sets, target_reps, target_load_kg, target_rpe, rest_seconds, notes, created_at, updated_at"
    )
    .maybeSingle();

  if (error) {
    return apiError(500, "WORKOUT_EXERCISE_UPDATE_FAILED", "Não foi possível salvar o exercício.");
  }

  if (!exercise) {
    return apiError(404, "WORKOUT_EXERCISE_NOT_FOUND", "Este exercício mudou. Recarregue o treino.");
  }

  return ok({ exercise });
}
