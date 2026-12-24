import type { SupabaseClient } from "@supabase/supabase-js";
import { fetchAllRows, fetchSessionSets } from "@/lib/api/paginate";
import {
  buildStudentProgress,
  type ProgressStudentInfo,
  type StudentProgressData,
} from "@/lib/progress";
import type {
  Database,
  ExerciseRow,
  SessionSetRow,
  WorkoutSessionRow,
} from "@/lib/supabase/types";

export function parseWeeksParam(raw: string | string[] | undefined): number {
  const value = Array.isArray(raw) ? raw[0] : raw;
  const parsed = Number(value);
  if (parsed === 4 || parsed === 8 || parsed === 12 || parsed === 520) return parsed;
  return 8;
}

export async function loadStudentProgress(
  supabase: SupabaseClient<Database>,
  student: ProgressStudentInfo,
  weeks: number,
  exerciseIdFilter?: string
): Promise<{ data: StudentProgressData | null; error: string | null }> {
  const sinceIso = new Date(Date.now() - weeks * 7 * 86_400_000).toISOString();

  const { data: sessions, error: sessionsError } = await fetchAllRows<WorkoutSessionRow>((from, to) =>
    supabase
      .from("workout_sessions")
      .select(
        "id, student_id, workout_id, title, started_at, completed_at, notes, pain_flag, pain_note, created_at, updated_at"
      )
      .eq("student_id", student.id)
      .not("completed_at", "is", null)
      .gte("started_at", sinceIso)
      .order("started_at", { ascending: true })
      .order("id", { ascending: true })
      .range(from, to)
  );

  if (sessionsError) {
    return { data: null, error: "Não foi possível carregar as sessões." };
  }

  const sessionRows = sessions;
  let setRows: SessionSetRow[] = [];
  let exerciseRows: Pick<ExerciseRow, "id" | "name" | "muscle_group">[] = [];

  if (sessionRows.length > 0) {
    const sessionIds = sessionRows.map((s) => s.id);
    const { data: sets, error: setsError } = await fetchSessionSets(supabase, sessionIds, exerciseIdFilter);

    if (setsError) {
      return { data: null, error: "Não foi possível carregar as séries." };
    }

    setRows = sets;
    const exerciseIds = Array.from(new Set(setRows.map((s) => s.exercise_id)));

    if (exerciseIds.length > 0) {
      const { data: exercises, error: exercisesError } = await supabase
        .from("exercises")
        .select("id, name, muscle_group")
        .in("id", exerciseIds);

      if (exercisesError) {
        return { data: null, error: "Não foi possível carregar os exercícios." };
      }

      exerciseRows = exercises ?? [];
    }
  }

  const workoutIds = Array.from(
    new Set(sessionRows.map((s) => s.workout_id).filter((id): id is string => Boolean(id)))
  );
  const workoutTitles = new Map<string, string>();

  if (workoutIds.length > 0) {
    const { data: workouts, error: workoutsError } = await supabase
      .from("workouts")
      .select("id, title")
      .in("id", workoutIds);

    if (workoutsError) {
      return { data: null, error: "Não foi possível carregar os treinos." };
    }

    for (const workout of workouts ?? []) workoutTitles.set(workout.id, workout.title);
  }

  return {
    data: buildStudentProgress({
      student,
      weeks,
      sessions: sessionRows,
      sets: setRows,
      exercises: exerciseRows,
      exerciseIdFilter,
      workoutTitles,
    }),
    error: null,
  };
}
