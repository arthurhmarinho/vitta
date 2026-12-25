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

  describe("progresso por treino", () => {
    function build(
      sessions: Array<[string, Partial<WorkoutSessionRow>]>,
      sets: Array<[string, string, number, number | null]>,
      workoutTitles?: Map<string, string>
    ) {
      return buildStudentProgress({
        student: STUDENT,
        weeks: 8,
        sessions: sessions.map(([id, extra], index) =>
          makeSession({
            id,
            started_at: `2026-12-${String(index + 1).padStart(2, "0")}T12:00:00.000Z`,
            completed_at: "2026-12-20T13:00:00.000Z",
            ...extra,
          })
        ),
        sets: sets.map(([session_id, exercise_id, load_kg, rpe], index) =>
          makeSet({ id: `s${index}`, session_id, exercise_id, set_number: index + 1, load_kg, reps: 8, rpe })
        ),
        exercises: [],
        workoutTitles,
      });
    }

    it("separa por treino sem partir a lista geral", () => {
      const result = build(
        [["a", { title: "Treino A" }], ["b", { title: "Treino B" }]],
        [["a", "ex-1", 60, 7], ["b", "ex-1", 62, 7]]
      );
      expect(result.workouts.map((w) => w.title)).toEqual(["Treino B", "Treino A"]);
      expect(result.exercises).toHaveLength(1);
      expect(result.summary.sessions_count).toBe(2);
    });

    it("junta treino renomeado e sessão importada de mesmo título", () => {
      const result = build(
        [["a", { title: "Antigo", workout_id: "w1" }], ["b", { title: "  pernas ", workout_id: null }]],
        [["a", "ex-1", 60, null], ["b", "ex-1", 60, null]],
        new Map([["w1", "Pernas"]])
      );
      expect(result.workouts).toHaveLength(1);
      expect(result.workouts[0].sessions_count).toBe(2);
      expect(result.summary.avg_rpe).toBeNull();
    });

    it("progress_pct é a média das variações e ignora carga zero ou sessão única", () => {
      const result = build(
        [["a", {}], ["b", {}]],
        [
          ["a", "up", 100, 6], ["b", "up", 110, 8],
          ["a", "down", 100, 6], ["b", "down", 90, 6],
          ["a", "zero", 0, 6], ["b", "zero", 20, 6],
          ["b", "once", 50, 10],
        ]
      );
      expect(result.summary.progress_pct).toBe(0);
      expect(result.workouts[0].progress_pct).toBe(0);
      // Por série: 48/7. Por sessão daria outro número.
      expect(result.summary.avg_rpe).toBe(6.9);
    });

    it("progress_pct é null quando nenhum exercício serve; 81,25 é preservado", () => {
      const result = build([["a", {}]], [["a", "ex-1", 81.25, 8]]);
      expect(result.summary.progress_pct).toBeNull();
      expect(result.exercises[0].latest_load_kg).toBe(81.25);
      expect(result.exercises[0].series[0].sets[0].load_kg).toBe(81.25);
    });

    it("sessão às 00:30Z conta no dia anterior", () => {
      const result = build(
        [["a", { started_at: "2026-12-10T00:30:00.000Z" }]],
        [["a", "ex-1", 60, 8]]
      );
      expect(result.exercises[0].series[0].date_label).toBe("09.12");
      const grid = buildConsistencyGrid(
        [{ started_at: "2026-12-10T00:30:00.000Z", completed_at: "2026-12-10T01:00:00.000Z" }],
        4,
        new Date("2026-12-10T01:00:00.000Z")
      );
      expect(grid.days[27]).toEqual({ date: "2026-12-09", done: true });
    });
  });

  it("mantém pain_flag em cada ponto da série", () => {
    const data = buildStudentProgress({
      student: STUDENT,
      weeks: 8,
      sessions: [makeSession({ pain_flag: true })],
      sets: [makeSet({})],
      exercises: [],
    });
    expect(data.exercises[0].series[0].pain_flag).toBe(true);
  });
});
