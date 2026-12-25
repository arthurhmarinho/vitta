import { describe, expect, it } from "vitest";
import type { ProgressExercise, ProgressSeriesPoint, ProgressWorkout } from "@/lib/progress";
import {
  buildWorkoutSessions,
  firstSetChange,
  progressHref,
  resolveProgressView,
} from "@/lib/progress-view";

function point(session: string, day: string, load: number, pain = false): ProgressSeriesPoint {
  return {
    session_id: session,
    date_label: day,
    started_at: `2026-12-${day}T10:00:00.000Z`,
    max_load_kg: load,
    avg_rpe: 8,
    pain_flag: pain,
    sets: [{ set_number: 1, load_kg: load, reps: 8, rpe: 8, notes: null }],
  };
}

function exercise(id: string, series: ProgressSeriesPoint[]): ProgressExercise {
  return {
    exercise_id: id,
    name: id,
    muscle_group: "",
    sessions_count: series.length,
    first_load_kg: 0,
    latest_load_kg: 0,
    delta_kg: 0,
    avg_rpe: null,
    suggested_next_load_kg: null,
    suggestion_reason: null,
    series,
  };
}

const supino = exercise("supino", [point("s1", "01", 90), point("s2", "08", 81, true)]);
const remada = exercise("remada", [point("s2", "08", 60)]);
const agacho = exercise("agacho", [point("s3", "09", 100)]);
const KEY = "peito & costas + a/b";

function workout(key: string, exercises: ProgressExercise[]): ProgressWorkout {
  return {
    key,
    title: key,
    last_session_at: "",
    sessions_count: 0,
    avg_rpe: null,
    progress_pct: null,
    exercises,
  };
}

const upper = workout(KEY, [supino, remada]);
const progress = {
  workouts: [upper, workout("pernas", [agacho])],
  exercises: [supino, remada, agacho],
};

describe("progress view", () => {
  it("resolve cada nível sem cair em outro item", () => {
    expect(resolveProgressView(progress, {})).toEqual({ level: "geral" });
    expect(resolveProgressView(progress, { treino: KEY })).toEqual({ level: "treino", workout: upper });
    expect(resolveProgressView(progress, { treino: KEY, exercicio: "supino" })).toEqual({
      level: "exercicio",
      workout: upper,
      exercise: supino,
    });
    expect(resolveProgressView(progress, { exercicio: "agacho" })).toEqual({
      level: "exercicio",
      workout: null,
      exercise: agacho,
    });
    expect(resolveProgressView(progress, { treino: KEY, exercicio: "agacho" })).toEqual({
      level: "ausente",
      workout: upper,
      missing: "exercicio",
    });
    expect(resolveProgressView(progress, { treino: "sumiu" })).toEqual({
      level: "ausente",
      workout: null,
      missing: "treino",
    });
  });

  it("a key vai e volta pela URL e weeks é preservado", () => {
    const href = progressHref("/app/progresso", { weeks: 520, treino: KEY, exercicio: null });
    const params = new URL(href, "http://x").searchParams;
    expect([...params]).toEqual([["weeks", "520"], ["treino", KEY]]);
    expect(progressHref("/app/progresso", {})).toBe("/app/progresso");
  });

  it("agrupa sessões da mais recente para a mais antiga, sem entrada vazia", () => {
    const sessions = buildWorkoutSessions(upper);
    expect(sessions.map((s) => [s.session_id, s.pain_flag, s.exercises.map((e) => e.name)])).toEqual([
      ["s2", true, ["supino", "remada"]],
      ["s1", false, ["supino"]],
    ]);
  });

  it("compara a primeira série da primeira e da última sessão", () => {
    expect(firstSetChange(supino)).toEqual({ first: 90, latest: 81 });
    expect(firstSetChange(exercise("vazio", []))).toBeNull();
  });
});
