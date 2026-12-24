import type {
  ExerciseRow,
  SessionSetRow,
  WorkoutSessionRow,
} from "@/lib/supabase/types";
import { saoPauloDate, titleKey } from "@/lib/format";

export type ProgressStudentInfo = {
  id: string;
  full_name: string;
  handle: string | null;
  avatar_url: string | null;
  weekly_goal: number;
};

export type ConsistencyDay = {
  date: string;
  done: boolean;
};

export type ConsistencySummary = {
  days: ConsistencyDay[];
  completed_sessions: number;
  target_sessions: number;
};

export type ProgressSeriesSet = {
  set_number: number;
  load_kg: number;
  reps: number;
  rpe: number | null;
  notes: string | null;
};

export type ProgressSeriesPoint = {
  session_id: string;
  date_label: string;
  started_at: string;
  max_load_kg: number;
  avg_rpe: number | null;
  pain_flag?: boolean;
  sets: ProgressSeriesSet[];
};

export type ProgressExercise = {
  exercise_id: string;
  name: string;
  muscle_group: string;
  sessions_count: number;
  first_load_kg: number;
  latest_load_kg: number;
  delta_kg: number;
  avg_rpe: number | null;
  suggested_next_load_kg: number | null;
  suggestion_reason: string | null;
  series: ProgressSeriesPoint[];
};

export type ProgressAlert = {
  session_id: string;
  title: string;
  started_at: string;
  pain_note: string | null;
};

export type ProgressSummary = {
  sessions_count: number;
  avg_rpe: number | null;
  progress_pct: number | null;
};

export type ProgressWorkout = ProgressSummary & {
  key: string;
  title: string;
  last_session_at: string;
  exercises: ProgressExercise[];
};

export type StudentProgressData = {
  student: ProgressStudentInfo;
  weeks: number;
  consistency: ConsistencySummary;
  exercises: ProgressExercise[];
  recent_alerts: ProgressAlert[];
  summary: ProgressSummary;
  workouts: ProgressWorkout[];
};

export type LoadSuggestion = {
  suggested_next_load_kg: number | null;
  suggestion_reason: string | null;
};

function round1(value: number): number {
  return Math.round(value * 10) / 10;
}

function round2(value: number): number {
  return Math.round(value * 100) / 100;
}

function average1(values: number[]): number | null {
  if (values.length === 0) return null;
  return round1(values.reduce((sum, val) => sum + val, 0) / values.length);
}

function formatDateLabel(iso: string): string {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return iso.slice(0, 10);
  const [, month, day] = saoPauloDate(date).split("-");
  return `${day}.${month}`;
}

export function buildConsistencyGrid(
  sessions: Array<Pick<WorkoutSessionRow, "started_at" | "completed_at">>,
  weeklyGoal: number,
  now: Date = new Date()
): ConsistencySummary {
  const normalizedGoal = Math.max(1, Math.min(7, Math.round(weeklyGoal || 4)));
  const doneDates = new Set<string>();

  for (const session of sessions) {
    if (!session.completed_at) continue;
    const timestamp = Date.parse(session.started_at);
    if (!Number.isFinite(timestamp)) continue;
    doneDates.add(saoPauloDate(new Date(timestamp)));
  }

  const endUtc = Date.parse(saoPauloDate(now));
  const days: ConsistencyDay[] = [];
  let completedSessions = 0;

  for (let offset = 27; offset >= 0; offset -= 1) {
    const key = new Date(endUtc - offset * 86_400_000).toISOString().slice(0, 10);
    const done = doneDates.has(key);
    days.push({ date: key, done });
    if (done) {
      completedSessions += 1;
    }
  }

  return {
    days,
    completed_sessions: completedSessions,
    target_sessions: normalizedGoal * 4,
  };
}

export function suggestNextLoadKg(
  series: Array<Pick<ProgressSeriesPoint, "max_load_kg" | "avg_rpe" | "pain_flag">>
): LoadSuggestion {
  if (series.length < 2) {
    return { suggested_next_load_kg: null, suggestion_reason: null };
  }

  const latest = series[series.length - 1];
  if (latest.max_load_kg <= 0 || latest.pain_flag) {
    return { suggested_next_load_kg: null, suggestion_reason: null };
  }

  if (latest.avg_rpe !== null && latest.avg_rpe <= 8.0) {
    return {
      suggested_next_load_kg: round2(latest.max_load_kg + 2.5),
      suggestion_reason: "PSE controlado na última sessão. Quem decide é o coach.",
    };
  }

  if (latest.avg_rpe !== null && latest.avg_rpe >= 9.2) {
    return {
      suggested_next_load_kg: round2(latest.max_load_kg),
      suggestion_reason:
        "Esforço alto na última sessão — consolidar carga atual. Quem decide é o coach.",
    };
  }

  return { suggested_next_load_kg: null, suggestion_reason: null };
}

/** `sessions` já vem só com as concluídas. */
function buildExercises(
  sessions: WorkoutSessionRow[],
  sets: SessionSetRow[],
  exercises: Pick<ExerciseRow, "id" | "name" | "muscle_group">[],
  exerciseIdFilter?: string
): ProgressExercise[] {
  const sessionMap = new Map(sessions.map((s) => [s.id, s]));
  const exerciseMap = new Map(exercises.map((e) => [e.id, e]));

  const setsByExerciseAndSession = new Map<string, Map<string, SessionSetRow[]>>();

  for (const set of sets) {
    if (!sessionMap.has(set.session_id)) continue;
    if (exerciseIdFilter && set.exercise_id !== exerciseIdFilter) continue;

    let bySession = setsByExerciseAndSession.get(set.exercise_id);
    if (!bySession) {
      bySession = new Map<string, SessionSetRow[]>();
      setsByExerciseAndSession.set(set.exercise_id, bySession);
    }

    const list = bySession.get(set.session_id) ?? [];
    list.push(set);
    bySession.set(set.session_id, list);
  }

  const progressExercises: ProgressExercise[] = [];

  for (const [exerciseId, bySession] of setsByExerciseAndSession.entries()) {
    const meta = exerciseMap.get(exerciseId);
    const orderedSessionIds = Array.from(bySession.keys()).sort((a, b) => {
      const sa = sessionMap.get(a);
      const sb = sessionMap.get(b);
      return Date.parse(sa?.started_at ?? "") - Date.parse(sb?.started_at ?? "");
    });

    const series: ProgressSeriesPoint[] = orderedSessionIds.map((sessionId) => {
      const session = sessionMap.get(sessionId)!;
      const orderedSets = (bySession.get(sessionId) ?? [])
        .slice()
        .sort((a, b) => a.set_number - b.set_number);

      const maxLoadKg = orderedSets.reduce(
        (max, item) => (item.load_kg > max ? item.load_kg : max),
        0
      );
      const rpeValues = orderedSets
        .map((item) => item.rpe)
        .filter((val): val is number => val !== null && val !== undefined);
      const avgRpe =
        rpeValues.length > 0
          ? round1(rpeValues.reduce((sum, val) => sum + val, 0) / rpeValues.length)
          : null;

      return {
        session_id: session.id,
        date_label: formatDateLabel(session.started_at),
        started_at: session.started_at,
        max_load_kg: round2(maxLoadKg),
        avg_rpe: avgRpe,
        pain_flag: session.pain_flag,
        sets: orderedSets.map((item) => ({
          set_number: item.set_number,
          load_kg: round2(item.load_kg),
          reps: item.reps,
          rpe: item.rpe,
          notes: item.notes,
        })),
      };
    });

    if (series.length === 0) continue;

    const firstLoadKg = series[0].max_load_kg;
    const latestLoadKg = series[series.length - 1].max_load_kg;
    const deltaKg = round2(latestLoadKg - firstLoadKg);
    const seriesRpes = series
      .map((point) => point.avg_rpe)
      .filter((val): val is number => val !== null);
    const overallAvgRpe =
      seriesRpes.length > 0
        ? round1(seriesRpes.reduce((sum, val) => sum + val, 0) / seriesRpes.length)
        : null;

    const suggestion = suggestNextLoadKg(series);

    progressExercises.push({
      exercise_id: exerciseId,
      name: meta?.name ?? "Exercício",
      muscle_group: meta?.muscle_group ?? "",
      sessions_count: series.length,
      first_load_kg: firstLoadKg,
      latest_load_kg: latestLoadKg,
      delta_kg: deltaKg,
      avg_rpe: overallAvgRpe,
      suggested_next_load_kg: suggestion.suggested_next_load_kg,
      suggestion_reason: suggestion.suggestion_reason,
      series: series.map((point) => ({
        session_id: point.session_id,
        date_label: point.date_label,
        started_at: point.started_at,
        max_load_kg: point.max_load_kg,
        avg_rpe: point.avg_rpe,
        sets: point.sets,
      })),
    });
  }

  progressExercises.sort((a, b) => {
    if (b.sessions_count !== a.sessions_count) {
      return b.sessions_count - a.sessions_count;
    }
    return a.name.localeCompare(b.name, "pt-BR");
  });

  return progressExercises;
}

function summarize(sessionsCount: number, exercises: ProgressExercise[]): ProgressSummary {
  const rpes = exercises
    .flatMap((exercise) => exercise.series.flatMap((point) => point.sets.map((set) => set.rpe)))
    .filter((val): val is number => val !== null);
  const changes = exercises
    .filter((exercise) => exercise.series.length >= 2 && exercise.first_load_kg > 0)
    .map((e) => ((e.latest_load_kg - e.first_load_kg) / e.first_load_kg) * 100);
  return {
    sessions_count: sessionsCount,
    avg_rpe: average1(rpes),
    progress_pct: average1(changes),
  };
}

type BuildStudentProgressInput = {
  student: ProgressStudentInfo;
  weeks: number;
  sessions: WorkoutSessionRow[];
  sets: SessionSetRow[];
  exercises: Pick<ExerciseRow, "id" | "name" | "muscle_group">[];
  exerciseIdFilter?: string;
  workoutTitles?: Map<string, string>;
  now?: Date;
};

export function buildStudentProgress({
  student,
  weeks,
  sessions,
  sets,
  exercises,
  exerciseIdFilter,
  workoutTitles,
  now = new Date(),
}: BuildStudentProgressInput): StudentProgressData {
  const completedSessions = sessions
    .filter((session) => Boolean(session.completed_at))
    .sort((a, b) => Date.parse(a.started_at) - Date.parse(b.started_at));

  const progressExercises = buildExercises(completedSessions, sets, exercises, exerciseIdFilter);

  // Só contam as sessões com ao menos uma série no resultado.
  const countedIds = new Set(
    progressExercises.flatMap((exercise) => exercise.series.map((point) => point.session_id))
  );
  const groups = new Map<string, { title: string; sessions: WorkoutSessionRow[] }>();
  for (const session of completedSessions) {
    if (!countedIds.has(session.id)) continue;
    const title =
      (session.workout_id ? workoutTitles?.get(session.workout_id) : undefined) ?? session.title;
    const key = titleKey(title);
    const group = groups.get(key) ?? { title, sessions: [] };
    group.title = title; // ordem crescente: fica o da sessão mais recente
    group.sessions.push(session);
    groups.set(key, group);
  }

  const workouts: ProgressWorkout[] = Array.from(groups, ([key, group]) => {
    const groupExercises = buildExercises(group.sessions, sets, exercises, exerciseIdFilter);
    return {
      key,
      title: group.title,
      last_session_at: group.sessions[group.sessions.length - 1].started_at,
      ...summarize(group.sessions.length, groupExercises),
      exercises: groupExercises,
    };
  }).sort((a, b) => Date.parse(b.last_session_at) - Date.parse(a.last_session_at));

  const recentAlerts: ProgressAlert[] = completedSessions
    .filter((session) => session.pain_flag)
    .sort((a, b) => Date.parse(b.started_at) - Date.parse(a.started_at))
    .slice(0, 6)
    .map((session) => ({
      session_id: session.id,
      title: session.title,
      started_at: session.started_at,
      pain_note: session.pain_note,
    }));

  return {
    student,
    weeks,
    consistency: buildConsistencyGrid(completedSessions, student.weekly_goal, now),
    exercises: progressExercises,
    recent_alerts: recentAlerts,
    summary: summarize(countedIds.size, progressExercises),
    workouts,
  };
}
