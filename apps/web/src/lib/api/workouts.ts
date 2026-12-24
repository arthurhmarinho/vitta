import type { AuthenticatedContext } from "@/lib/api/auth";
import { fetchAllRows, inBatches } from "@/lib/api/paginate";
import type { WorkoutExerciseRow, WorkoutRow } from "@/lib/supabase/types";

export type HydratedExerciseSummary = {
  id: string;
  name: string;
  muscle_group: string;
  equipment: string | null;
};

export type HydratedWorkoutExercise = WorkoutExerciseRow & {
  exercise: HydratedExerciseSummary | null;
};

export type HydratedProfileSummary = {
  id: string;
  full_name: string;
  handle: string | null;
};

export type HydratedWorkout = WorkoutRow & {
  exercises: HydratedWorkoutExercise[];
  student?: HydratedProfileSummary | null;
  coach?: HydratedProfileSummary | null;
};

export async function hydrateWorkouts(
  supabase: AuthenticatedContext["supabase"],
  workouts: WorkoutRow[],
  options: { includeStudent?: boolean; includeCoach?: boolean } = {}
): Promise<{ data: HydratedWorkout[] | null; error: string | null }> {
  if (workouts.length === 0) {
    return { data: [], error: null };
  }

  const workoutIds = workouts.map((w) => w.id);

  const { data: items, error: itemsError } = await inBatches(workoutIds, (ids) =>
    fetchAllRows<WorkoutExerciseRow>((from, to) =>
      supabase
        .from("workout_exercises")
        .select(
          "id, workout_id, exercise_id, sort_order, target_sets, target_reps, target_load_kg, target_rpe, rest_seconds, notes, created_at, updated_at"
        )
        .in("workout_id", ids)
        .order("workout_id", { ascending: true })
        .order("sort_order", { ascending: true })
        .order("id", { ascending: true })
        .range(from, to)
    )
  );

  if (itemsError) {
    return { data: null, error: "WORKOUT_EXERCISES_FETCH_FAILED" };
  }

  const exerciseIds = Array.from(new Set(items.map((item) => item.exercise_id)));
  const profileIds = new Set<string>();

  if (options.includeStudent) {
    for (const w of workouts) {
      if (w.student_id) profileIds.add(w.student_id);
    }
  }
  if (options.includeCoach) {
    for (const w of workouts) {
      profileIds.add(w.coach_id);
    }
  }

  const [exercisesRes, profilesRes] = await Promise.all([
    inBatches(exerciseIds, (ids) =>
      supabase.from("exercises").select("id, name, muscle_group, equipment").in("id", ids)
    ),
    inBatches(Array.from(profileIds), (ids) =>
      supabase.from("profiles").select("id, full_name, handle").in("id", ids)
    ),
  ]);

  if (exercisesRes.error || profilesRes.error) {
    return { data: null, error: "WORKOUT_HYDRATION_FAILED" };
  }

  const exerciseMap = new Map<string, HydratedExerciseSummary>(
    exercisesRes.data.map((ex) => [ex.id, ex])
  );
  const profileMap = new Map<string, HydratedProfileSummary>(
    profilesRes.data.map((p) => [p.id, p])
  );

  const itemsByWorkout = new Map<string, HydratedWorkoutExercise[]>();
  for (const item of items) {
    const list = itemsByWorkout.get(item.workout_id) ?? [];
    list.push({
      ...item,
      exercise: exerciseMap.get(item.exercise_id) ?? null,
    });
    itemsByWorkout.set(item.workout_id, list);
  }

  const hydrated: HydratedWorkout[] = workouts.map((w) => {
    const base: HydratedWorkout = {
      ...w,
      exercises: itemsByWorkout.get(w.id) ?? [],
    };
    if (options.includeStudent) {
      base.student = w.student_id ? (profileMap.get(w.student_id) ?? null) : null;
    }
    if (options.includeCoach) {
      base.coach = profileMap.get(w.coach_id) ?? null;
    }
    return base;
  });

  return { data: hydrated, error: null };
}
