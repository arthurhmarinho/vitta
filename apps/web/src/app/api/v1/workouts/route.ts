import { getAuthenticatedClient, requireCoach } from "@/lib/api/auth";
import { apiError, created, ok, parseJsonBody } from "@/lib/api/response";
import { hydrateWorkouts } from "@/lib/api/workouts";
import { uuidSchema } from "@/lib/schemas/common";
import { createWorkoutSchema } from "@/lib/schemas/workouts";

export async function GET(request: Request) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const { data: profile, error: profileError } = await ctx.supabase
    .from("profiles")
    .select("role")
    .eq("id", ctx.user.id)
    .maybeSingle();

  if (profileError) {
    return apiError(500, "PROFILE_FETCH_FAILED", "Não foi possível verificar o perfil.");
  }

  const isCoach = profile?.role === "coach";
  const url = new URL(request.url);

  if (!isCoach) {
    const { data: workouts, error } = await ctx.supabase
      .from("workouts")
      .select(
        "id, coach_id, student_id, title, coach_note, estimated_minutes, sort_order, is_active, created_at, updated_at"
      )
      .eq("student_id", ctx.user.id)
      .eq("is_active", true)
      .order("sort_order", { ascending: true })
      .order("updated_at", { ascending: false });

    if (error) {
      return apiError(500, "WORKOUTS_FETCH_FAILED", "Não foi possível carregar os treinos.");
    }

    const hydrated = await hydrateWorkouts(ctx.supabase, workouts ?? [], {
      includeCoach: true,
    });
    if (hydrated.error || !hydrated.data) {
      return apiError(500, "WORKOUTS_FETCH_FAILED", "Não foi possível carregar os exercícios dos treinos.");
    }

    return ok({ workouts: hydrated.data });
  }

  const studentId = url.searchParams.get("student_id");
  const templatesOnly = url.searchParams.get("templates") === "true";

  if (studentId && !uuidSchema.safeParse(studentId).success) {
    return apiError(400, "INVALID_ID", "ID de aluno inválido.");
  }

  let query = ctx.supabase
    .from("workouts")
    .select(
      "id, coach_id, student_id, title, coach_note, estimated_minutes, sort_order, is_active, created_at, updated_at"
    )
    .eq("coach_id", ctx.user.id)
    .order("updated_at", { ascending: false });

  if (templatesOnly) {
    query = query.is("student_id", null);
  } else if (studentId) {
    query = query.eq("student_id", studentId);
  }

  const { data: workouts, error } = await query;
  if (error) {
    return apiError(500, "WORKOUTS_FETCH_FAILED", "Não foi possível carregar os treinos.");
  }

  const hydrated = await hydrateWorkouts(ctx.supabase, workouts ?? [], {
    includeStudent: true,
  });
  if (hydrated.error || !hydrated.data) {
    return apiError(500, "WORKOUTS_FETCH_FAILED", "Não foi possível carregar os detalhes dos treinos.");
  }

  return ok({ workouts: hydrated.data });
}

export async function POST(request: Request) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const forbidden = await requireCoach(ctx);
  if (forbidden) return forbidden;

  const body = await parseJsonBody(request, createWorkoutSchema);
  if (!body.ok) {
    return body.response;
  }

  const { data: workout, error: workoutError } = await ctx.supabase
    .from("workouts")
    .insert({
      coach_id: ctx.user.id,
      student_id: body.data.student_id ?? null,
      title: body.data.title,
      coach_note: body.data.coach_note ?? null,
      estimated_minutes: body.data.estimated_minutes ?? null,
      sort_order: body.data.sort_order,
      is_active: body.data.is_active,
    })
    .select(
      "id, coach_id, student_id, title, coach_note, estimated_minutes, sort_order, is_active, created_at, updated_at"
    )
    .single();

  if (workoutError || !workout) {
    if (workoutError?.code === "42501") {
      return apiError(403, "STUDENT_NOT_LINKED", "Aluno não está vinculado à sua turma.");
    }
    return apiError(500, "WORKOUT_CREATE_FAILED", "Não foi possível criar o treino.");
  }

  const rows = body.data.exercises.map((item, index) => ({
    workout_id: workout.id,
    exercise_id: item.exercise_id,
    sort_order: index,
    target_sets: item.target_sets,
    target_reps: item.target_reps,
    target_load_kg: item.target_load_kg ?? null,
    target_rpe: item.target_rpe ?? null,
    rest_seconds: item.rest_seconds ?? null,
    notes: item.notes ?? null,
  }));

  const { error: itemsError } = await ctx.supabase
    .from("workout_exercises")
    .insert(rows);

  if (itemsError) {
    await ctx.supabase
      .from("workouts")
      .delete()
      .eq("id", workout.id)
      .eq("coach_id", ctx.user.id);

    if (itemsError.code === "23503") {
      return apiError(400, "INVALID_EXERCISE", "Um ou mais exercícios informados não existem.");
    }
    return apiError(500, "WORKOUT_EXERCISES_CREATE_FAILED", "Não foi possível salvar os exercícios do treino.");
  }

  const hydrated = await hydrateWorkouts(ctx.supabase, [workout], {
    includeStudent: true,
  });

  if (hydrated.error || !hydrated.data || hydrated.data.length === 0) {
    return created({ workout: { ...workout, exercises: [] } });
  }

  return created({ workout: hydrated.data[0] });
}
