import { getAuthenticatedClient, requireCoach } from "@/lib/api/auth";
import { apiError, ok, parseJsonBody } from "@/lib/api/response";
import { uuidSchema } from "@/lib/schemas/common";
import { updateExerciseSchema } from "@/lib/schemas/exercises";

type RouteContext = {
  params: Promise<{ id: string }>;
};

export async function PATCH(request: Request, context: RouteContext) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const forbidden = await requireCoach(ctx);
  if (forbidden) return forbidden;

  const { id } = await context.params;
  if (!uuidSchema.safeParse(id).success) {
    return apiError(400, "INVALID_ID", "ID de exercício inválido.");
  }

  const body = await parseJsonBody(request, updateExerciseSchema);
  if (!body.ok) {
    return body.response;
  }

  const updates: {
    name?: string;
    muscle_group?: string;
    equipment?: string | null;
    notes?: string | null;
  } = {};

  if (body.data.name !== undefined) updates.name = body.data.name;
  if (body.data.muscle_group !== undefined) updates.muscle_group = body.data.muscle_group;
  if (body.data.equipment !== undefined) updates.equipment = body.data.equipment;
  if (body.data.notes !== undefined) updates.notes = body.data.notes;

  const { data: exercise, error } = await ctx.supabase
    .from("exercises")
    .update(updates)
    .eq("id", id)
    .eq("coach_id", ctx.user.id)
    .select("id, coach_id, name, muscle_group, equipment, notes, created_at, updated_at")
    .maybeSingle();

  if (error) {
    if (error.code === "23505") {
      return apiError(409, "EXERCISE_EXISTS", "Já existe um exercício com este nome.");
    }
    return apiError(500, "EXERCISE_UPDATE_FAILED", "Não foi possível atualizar o exercício.");
  }

  if (!exercise) {
    return apiError(404, "EXERCISE_NOT_FOUND", "Exercício não encontrado ou não pertence a você.");
  }

  return ok({ exercise });
}

export async function DELETE(request: Request, context: RouteContext) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const forbidden = await requireCoach(ctx);
  if (forbidden) return forbidden;

  const { id } = await context.params;
  if (!uuidSchema.safeParse(id).success) {
    return apiError(400, "INVALID_ID", "ID de exercício inválido.");
  }

  const { data: deleted, error } = await ctx.supabase
    .from("exercises")
    .delete()
    .eq("id", id)
    .eq("coach_id", ctx.user.id)
    .select("id")
    .maybeSingle();

  if (error) {
    if (error.code === "23503") {
      return apiError(
        409,
        "EXERCISE_IN_USE",
        "Este exercício já está sendo usado em um treino ou histórico."
      );
    }
    return apiError(500, "EXERCISE_DELETE_FAILED", "Não foi possível excluir o exercício.");
  }

  if (!deleted) {
    return apiError(404, "EXERCISE_NOT_FOUND", "Exercício não encontrado ou não pertence a você.");
  }

  return ok({ deleted: true });
}
