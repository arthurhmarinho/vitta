import type {
  ProgressExercise,
  ProgressSeriesSet,
  ProgressWorkout,
  StudentProgressData,
} from "@/lib/progress";

export type ProgressView =
  | { level: "geral" }
  | { level: "treino"; workout: ProgressWorkout }
  | { level: "exercicio"; workout: ProgressWorkout | null; exercise: ProgressExercise }
  | { level: "ausente"; workout: ProgressWorkout | null; missing: "treino" | "exercicio" };

type ViewParams = { treino?: string | null; exercicio?: string | null };

export function resolveProgressView(
  progress: Pick<StudentProgressData, "workouts" | "exercises">,
  { treino, exercicio }: ViewParams
): ProgressView {
  const workout = treino ? (progress.workouts.find((item) => item.key === treino) ?? null) : null;
  if (treino && !workout) return { level: "ausente", workout: null, missing: "treino" };
  if (!exercicio) return workout ? { level: "treino", workout } : { level: "geral" };

  const exercise = (workout ?? progress).exercises.find((item) => item.exercise_id === exercicio);
  return exercise
    ? { level: "exercicio", workout, exercise }
    : { level: "ausente", workout, missing: "exercicio" };
}

export function progressHref(
  basePath: string,
  { weeks, treino, exercicio }: ViewParams & { weeks?: number | null }
): string {
  const params = new URLSearchParams();
  if (weeks != null) params.set("weeks", String(weeks));
  if (treino != null) params.set("treino", treino);
  if (exercicio != null) params.set("exercicio", exercicio);
  const query = params.toString();
  return query ? `${basePath}?${query}` : basePath;
}

export type WorkoutSession = {
  session_id: string;
  started_at: string;
  pain_flag: boolean;
  exercises: { exercise_id: string; name: string; sets: ProgressSeriesSet[] }[];
};

/** Sessões do treino, da mais recente para a mais antiga; exercícios na ordem de `workout.exercises`. */
export function buildWorkoutSessions(workout: Pick<ProgressWorkout, "exercises">): WorkoutSession[] {
  const sessions = new Map<string, WorkoutSession>();
  for (const { exercise_id, name, series } of workout.exercises) {
    for (const point of series) {
      const session = sessions.get(point.session_id) ?? {
        session_id: point.session_id,
        started_at: point.started_at,
        pain_flag: Boolean(point.pain_flag),
        exercises: [],
      };
      session.exercises.push({ exercise_id, name, sets: point.sets });
      sessions.set(point.session_id, session);
    }
  }
  return Array.from(sessions.values()).sort(
    (a, b) => Date.parse(b.started_at) - Date.parse(a.started_at)
  );
}

/** Carga da primeira série na primeira e na última sessão. */
export function firstSetChange(
  exercise: Pick<ProgressExercise, "series">
): { first: number; latest: number } | null {
  const first = exercise.series[0]?.sets[0];
  const latest = exercise.series[exercise.series.length - 1]?.sets[0];
  return first && latest ? { first: first.load_kg, latest: latest.load_kg } : null;
}
