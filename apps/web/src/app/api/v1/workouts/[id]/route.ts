import { getAuthenticatedClient, requireCoach } from "@/lib/api/auth";
import { apiError, ok, parseJsonBody } from "@/lib/api/response";
import { hydrateWorkouts } from "@/lib/api/workouts";
import { uuidSchema } from "@/lib/schemas/common";
import { updateWorkoutSchema } from "@/lib/schemas/workouts";

type RouteContext = {
  params: Promise<{ id: string }>;
};

export async function GET(request: Request, context: RouteContext) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const { id } = await context.params;
  if (!uuidSchema.safeParse(id).success) {
    return apiError(400, "INVALID_ID", "ID de treino inválido.");
  }

  const { data: workout, error } = await ctx.supabase
    .from("workouts")
    .select(
      "id, coach_id, student_id, title, coach_note, estimated_minutes, sort_order, is_active, created_at, updated_at"
    )
    .eq("id", id)
    .maybeSingle();

  if (error) {
    return apiError(500, "WORKOUT_FETCH_FAILED", "Não foi possível carregar o treino.");
  }

  if (!workout) {
    return apiError(404, "WORKOUT_NOT_FOUND", "Treino não encontrado.");
  }

  const hydrated = await hydrateWorkouts(ctx.supabase, [workout], {
    includeStudent: true,
    includeCoach: true,
  });

  if (hydrated.error || !hydrated.data || hydrated.data.length === 0) {
    return apiError(500, "WORKOUT_FETCH_FAILED", "Não foi possível carregar os exercícios do treino.");
  }

  return ok({ workout: hydrated.data[0] });
}

export async function PATCH(request: Request, context: RouteContext) {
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

  const body = await parseJsonBody(request, updateWorkoutSchema);
  if (!body.ok) {
    return body.response;
  }

  const { data: existing, error: existingError } = await ctx.supabase
    .from("workouts")
    .select(
      "id, coach_id, student_id, title, coach_note, estimated_minutes, sort_order, is_active, created_at, updated_at"
    )
    .eq("id", id)
    .eq("coach_id", ctx.user.id)
    .maybeSingle();

  if (existingError) {
    return apiError(500, "WORKOUT_UPDATE_FAILED", "Não foi possível localizar o treino.");
  }

  if (!existing) {
    return apiError(404, "WORKOUT_NOT_FOUND", "Treino não encontrado.");
  }

  const updates: {
    title?: string;
    student_id?: string | null;
    coach_note?: string | null;
    estimated_minutes?: number | null;
    sort_order?: number;
    is_active?: boolean;
  } = {};

  if (body.data.title !== undefined) updates.title = body.data.title;
  if (body.data.student_id !== undefined) updates.student_id = body.data.student_id;
  if (body.data.coach_note !== undefined) updates.coach_note = body.data.coach_note || null;
  if (body.data.estimated_minutes !== undefined) updates.estimated_minutes = body.data.estimated_minutes;
  if (body.data.sort_order !== undefined) updates.sort_order = body.data.sort_order;
  if (body.data.is_active !== undefined) updates.is_active = body.data.is_active;

  if (body.data.exercises !== undefined) {
    const requestedExerciseIds = Array.from(
      new Set(body.data.exercises.map((item) => item.exercise_id))
    );
    const { data: validExercises, error: exerciseCheckError } = await ctx.supabase
      .from("exercises")
      .select("id")
      .in("id", requestedExerciseIds);

    if (exerciseCheckError) {
      return apiError(500, "WORKOUT_EXERCISES_UPDATE_FAILED", "Não foi possível validar os exercícios.");
    }

    if ((validExercises?.length ?? 0) !== requestedExerciseIds.length) {
      return apiError(400, "INVALID_EXERCISE", "Um ou mais exercícios informados não existem.");
    }
  }

  let currentWorkout = existing;

  if (Object.keys(updates).length > 0) {
    const { data: updated, error: updateError } = await ctx.supabase
      .from("workouts")
      .update(updates)
      .eq("id", id)
      .eq("coach_id", ctx.user.id)
      .select(
        "id, coach_id, student_id, title, coach_note, estimated_minutes, sort_order, is_active, created_at, updated_at"
      )
      .maybeSingle();

    if (updateError) {
      if (updateError.code === "42501") {
        return apiError(403, "STUDENT_NOT_LINKED", "Aluno não está vinculado à sua turma.");
      }
      return apiError(500, "WORKOUT_UPDATE_FAILED", "Não foi possível atualizar o treino.");
    }

    if (!updated) {
      return apiError(404, "WORKOUT_NOT_FOUND", "Treino não encontrado.");
    }

    currentWorkout = updated;
  }

  if (body.data.exercises !== undefined) {
    // Grava os novos antes de apagar os antigos: uma falha no meio não perde o treino.
    const { data: previousItems, error: previousItemsError } = await ctx.supabase
      .from("workout_exercises")
      .select("id")
      .eq("workout_id", id);

    if (previousItemsError) {
      return apiError(500, "WORKOUT_EXERCISES_UPDATE_FAILED", "Não foi possível carregar os exercícios atuais.");
    }

    const rows = body.data.exercises.map((item, index) => ({
      workout_id: id,
      exercise_id: item.exercise_id,
      sort_order: index,
      target_sets: item.target_sets,
      target_reps: item.target_reps,
      target_load_kg: item.target_load_kg ?? null,
      target_rpe: item.target_rpe ?? null,
      rest_seconds: item.rest_seconds ?? null,
      notes: item.notes ?? null,
    }));

    const { data: inserted, error: insertError } = await ctx.supabase
      .from("workout_exercises")
      .insert(rows)
      .select("id");

    if (insertError) {
      if (insertError.code === "23503") {
        return apiError(400, "INVALID_EXERCISE", "Um ou mais exercícios informados não existem.");
      }
      return apiError(500, "WORKOUT_EXERCISES_UPDATE_FAILED", "Não foi possível salvar os exercícios.");
    }

    if (previousItems && previousItems.length > 0) {
      const { error: deleteError } = await ctx.supabase
        .from("workout_exercises")
        .delete()
        .in("id", previousItems.map((item) => item.id));

      if (deleteError) {
        await ctx.supabase
          .from("workout_exercises")
          .delete()
          .in("id", (inserted ?? []).map((item) => item.id));
        return apiError(500, "WORKOUT_EXERCISES_UPDATE_FAILED", "Não foi possível atualizar os exercícios.");
      }
    }
  }

  const hydrated = await hydrateWorkouts(ctx.supabase, [currentWorkout], {
    includeStudent: true,
  });

  if (hydrated.error || !hydrated.data || hydrated.data.length === 0) {
    return ok({ workout: { ...currentWorkout, exercises: [] } });
  }

  return ok({ workout: hydrated.data[0] });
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
    return apiError(400, "INVALID_ID", "ID de treino inválido.");
  }

  const { data: deleted, error } = await ctx.supabase
    .from("workouts")
    .delete()
    .eq("id", id)
    .eq("coach_id", ctx.user.id)
    .select("id")
    .maybeSingle();

  if (error) {
    return apiError(500, "WORKOUT_DELETE_FAILED", "Não foi possível excluir o treino.");
  }

  if (!deleted) {
    return apiError(404, "WORKOUT_NOT_FOUND", "Treino não encontrado.");
  }

  return ok({ deleted: true });
}
