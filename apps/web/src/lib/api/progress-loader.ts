import type { SupabaseClient } from "@supabase/supabase-js";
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
  if (parsed === 4 || parsed === 8 || parsed === 12) return parsed;
  return 8;
}

export async function loadStudentProgress(
  supabase: SupabaseClient<Database>,
  student: ProgressStudentInfo,
  weeks: number
): Promise<{ data: StudentProgressData | null; error: string | null }> {
  const sinceIso = new Date(Date.now() - weeks * 7 * 86_400_000).toISOString();

  const { data: sessions, error: sessionsError } = await supabase
    .from("workout_sessions")
    .select(
      "id, student_id, workout_id, title, started_at, completed_at, notes, pain_flag, pain_note, created_at, updated_at"
    )
    .eq("student_id", student.id)
    .not("completed_at", "is", null)
    .gte("started_at", sinceIso)
    .order("started_at", { ascending: true });

  if (sessionsError) {
    return { data: null, error: "Não foi possível carregar as sessões." };
  }

  const sessionRows: WorkoutSessionRow[] = sessions ?? [];
  let setRows: SessionSetRow[] = [];
  let exerciseRows: Pick<ExerciseRow, "id" | "name" | "muscle_group">[] = [];

  if (sessionRows.length > 0) {
    const sessionIds = sessionRows.map((s) => s.id);
    const { data: sets, error: setsError } = await supabase
      .from("session_sets")
      .select(
        "id, session_id, exercise_id, set_number, load_kg, reps, rpe, notes, performed_at, created_at, updated_at"
      )
      .in("session_id", sessionIds)
      .order("set_number", { ascending: true });

    if (setsError) {
      return { data: null, error: "Não foi possível carregar as séries." };
    }

    setRows = sets ?? [];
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

  return {
    data: buildStudentProgress({
      student,
      weeks,
      sessions: sessionRows,
      sets: setRows,
      exercises: exerciseRows,
    }),
    error: null,
  };
}
