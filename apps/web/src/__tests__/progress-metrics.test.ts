import { describe, expect, it } from "vitest";
import {
  buildConsistencyGrid,
  buildStudentProgress,
  suggestNextLoadKg,
} from "@/lib/progress";
import type { SessionSetRow, WorkoutSessionRow } from "@/lib/supabase/types";

const STUDENT = {
  id: "11111111-1111-4111-8111-111111111111",
  full_name: "Marina Silva",
  handle: "marina",
  avatar_url: null,
  weekly_goal: 4,
};

function makeSession(overrides: Partial<WorkoutSessionRow>): WorkoutSessionRow {
  return {
    id: "sess-1",
    student_id: STUDENT.id,
    workout_id: "w-1",
    title: "Inferiores A",
    started_at: "2026-12-10T10:00:00.000Z",
    completed_at: "2026-12-10T10:45:00.000Z",
    notes: null,
    pain_flag: false,
    pain_note: null,
    created_at: "2026-12-10T10:45:00.000Z",
    updated_at: "2026-12-10T10:45:00.000Z",
    ...overrides,
  };
}

function makeSet(overrides: Partial<SessionSetRow>): SessionSetRow {
  return {
    id: "set-1",
    session_id: "sess-1",
    exercise_id: "ex-1",
    set_number: 1,
    load_kg: 60,
    reps: 10,
    rpe: 7,
    notes: null,
    performed_at: "2026-12-10T10:10:00.000Z",
    created_at: "2026-12-10T10:45:00.000Z",
    updated_at: "2026-12-10T10:45:00.000Z",
    ...overrides,
  };
}

describe("progress metrics", () => {
  it("buildConsistencyGrid returns 28 chronological days and ignores incomplete sessions", () => {
    const now = new Date("2026-12-21T15:00:00.000Z");
    const result = buildConsistencyGrid(
      [
        { started_at: "2026-12-21T10:00:00.000Z", completed_at: "2026-12-21T10:45:00.000Z" },
        { started_at: "2026-12-19T10:00:00.000Z", completed_at: "2026-12-19T10:40:00.000Z" },
        { started_at: "2026-12-18T10:00:00.000Z", completed_at: null },
        { started_at: "2026-10-01T10:00:00.000Z", completed_at: "2026-10-01T10:50:00.000Z" },
      ],
      3,
      now
    );

    expect(result.days).toHaveLength(28);
    expect(result.days[0].date).toBe("2026-11-24");
    expect(result.days[27].date).toBe("2026-12-21");
    expect(result.days[27].done).toBe(true);
    expect(result.days[25].done).toBe(true);
    expect(result.days[24].done).toBe(false);
    expect(result.completed_sessions).toBe(2);
    expect(result.target_sessions).toBe(12);
  });

  it("suggestNextLoadKg applies conservative heuristic rules", () => {
    expect(
      suggestNextLoadKg([{ max_load_kg: 60, avg_rpe: 7.0, pain_flag: false }])
    ).toEqual({ suggested_next_load_kg: null, suggestion_reason: null });

    expect(
      suggestNextLoadKg([
        { max_load_kg: 60, avg_rpe: 7.5, pain_flag: false },
        { max_load_kg: 65, avg_rpe: 8.0, pain_flag: false },
      ])
    ).toEqual({
      suggested_next_load_kg: 67.5,
      suggestion_reason: "PSE controlado na última sessão. Quem decide é o coach.",
    });

    expect(
      suggestNextLoadKg([
        { max_load_kg: 60, avg_rpe: 8.0, pain_flag: false },
        { max_load_kg: 65, avg_rpe: 8.0, pain_flag: true },
      ])
    ).toEqual({ suggested_next_load_kg: null, suggestion_reason: null });

    expect(
      suggestNextLoadKg([
        { max_load_kg: 60, avg_rpe: 8.5, pain_flag: false },
        { max_load_kg: 70, avg_rpe: 9.2, pain_flag: false },
      ])
    ).toEqual({
      suggested_next_load_kg: 70,
      suggestion_reason:
        "Esforço alto na última sessão — consolidar carga atual. Quem decide é o coach.",
    });

    expect(
      suggestNextLoadKg([
        { max_load_kg: 60, avg_rpe: 8.0, pain_flag: false },
        { max_load_kg: 62.5, avg_rpe: 8.5, pain_flag: false },
      ])
    ).toEqual({ suggested_next_load_kg: null, suggestion_reason: null });
  });

  it("buildStudentProgress aggregates exercises, deltas, series, and pain alerts", () => {
    const s1 = makeSession({
      id: "sess-1",
      started_at: "2026-12-07T10:00:00.000Z",
      completed_at: "2026-12-07T10:45:00.000Z",
    });
    const s2 = makeSession({
      id: "sess-2",
      title: "Inferiores B",
      started_at: "2026-12-14T10:00:00.000Z",
      completed_at: "2026-12-14T10:45:00.000Z",
      pain_flag: true,
      pain_note: "Desconforto leve no joelho",
    });
    const s3 = makeSession({
      id: "sess-3",
      started_at: "2026-12-21T10:00:00.000Z",
      completed_at: "2026-12-21T10:45:00.000Z",
    });

    const sets: SessionSetRow[] = [
      makeSet({ id: "a", session_id: "sess-1", exercise_id: "ex-1", set_number: 1, load_kg: 60, reps: 10, rpe: 7 }),
      makeSet({ id: "b", session_id: "sess-1", exercise_id: "ex-1", set_number: 2, load_kg: 62.5, reps: 8, rpe: 8 }),
      makeSet({ id: "c", session_id: "sess-2", exercise_id: "ex-1", set_number: 1, load_kg: 65, reps: 8, rpe: 8 }),
      makeSet({ id: "d", session_id: "sess-3", exercise_id: "ex-1", set_number: 1, load_kg: 67.5, reps: 8, rpe: 7 }),
      makeSet({ id: "e", session_id: "sess-3", exercise_id: "ex-1", set_number: 2, load_kg: 67.5, reps: 8, rpe: 8 }),
    ];

    const result = buildStudentProgress({
      student: STUDENT,
      weeks: 8,
      sessions: [s3, s1, s2],
      sets,
      exercises: [{ id: "ex-1", name: "Agachamento livre", muscle_group: "Pernas" }],
      now: new Date("2026-12-21T18:00:00.000Z"),
    });

    expect(result.exercises).toHaveLength(1);
    const squat = result.exercises[0];
    expect(squat.first_load_kg).toBe(62.5);
    expect(squat.latest_load_kg).toBe(67.5);
    expect(squat.delta_kg).toBe(5);
    expect(squat.sessions_count).toBe(3);
    expect(squat.series.map((p) => p.date_label)).toEqual(["07.12", "14.12", "21.12"]);
    expect(squat.suggested_next_load_kg).toBe(70);
    expect(result.recent_alerts).toEqual([
      {
        session_id: "sess-2",
        title: "Inferiores B",
        started_at: "2026-12-14T10:00:00.000Z",
        pain_note: "Desconforto leve no joelho",
      },
    ]);
    expect(result.consistency.completed_sessions).toBe(3);
    expect(result.consistency.target_sessions).toBe(16);
  });
});
