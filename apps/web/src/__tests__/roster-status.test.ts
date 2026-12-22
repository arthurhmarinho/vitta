import { describe, expect, it } from "vitest";
import {
  computeStudentAlertStatus,
  sortByAlertPriority,
  type RosterSessionInput,
} from "@/lib/roster-status";

const NOW = new Date("2026-12-21T15:00:00.000Z");

function daysAgo(days: number): string {
  return new Date(NOW.getTime() - days * 86_400_000).toISOString();
}

function makeSession(
  overrides: Partial<RosterSessionInput> = {}
): RosterSessionInput {
  return {
    started_at: daysAgo(1),
    completed_at: daysAgo(1),
    pain_flag: false,
    pain_note: null,
    ...overrides,
  };
}

describe("computeStudentAlertStatus", () => {
  it("classifies pain within last 7 days with custom note", () => {
    const result = computeStudentAlertStatus(
      [
        makeSession({ started_at: daysAgo(2), completed_at: daysAgo(2), pain_flag: true, pain_note: "Desconforto no joelho" }),
        makeSession({ started_at: daysAgo(5), completed_at: daysAgo(5), pain_flag: true, pain_note: "Ombro esquerdo" }),
      ],
      4,
      daysAgo(30),
      NOW
    );

    expect(result.alert_status).toBe("pain");
    expect(result.latest_pain_note).toBe("Desconforto no joelho");
    expect(result.sessions_this_week).toBe(2);
    expect(result.last_session_at).toBe(daysAgo(2));
  });

  it("uses fallback pain note when pain_note is empty or null", () => {
    const result = computeStudentAlertStatus(
      [makeSession({ started_at: daysAgo(1), completed_at: daysAgo(1), pain_flag: true, pain_note: "   " })],
      4,
      daysAgo(30),
      NOW
    );

    expect(result.alert_status).toBe("pain");
    expect(result.latest_pain_note).toBe("Dor reportada");
  });

  it("ignores pain flags older than 7 days", () => {
    const result = computeStudentAlertStatus(
      [
        makeSession({ started_at: daysAgo(1), completed_at: daysAgo(1), pain_flag: false }),
        makeSession({ started_at: daysAgo(10), completed_at: daysAgo(10), pain_flag: true, pain_note: "Dor antiga" }),
      ],
      4,
      daysAgo(30),
      NOW
    );

    expect(result.alert_status).toBe("ok");
    expect(result.latest_pain_note).toBeNull();
    expect(result.sessions_this_week).toBe(1);
  });

  it("classifies idle when last completed session is >= 4 days ago", () => {
    const result = computeStudentAlertStatus(
      [makeSession({ started_at: daysAgo(4), completed_at: daysAgo(4) })],
      4,
      daysAgo(30),
      NOW
    );

    expect(result.alert_status).toBe("idle");
    expect(result.sessions_this_week).toBe(1);
    expect(result.last_session_at).toBe(daysAgo(4));
  });

  it("classifies idle when student has no sessions and linked >= 4 days ago", () => {
    const result = computeStudentAlertStatus([], 4, daysAgo(6), NOW);

    expect(result.alert_status).toBe("idle");
    expect(result.sessions_this_week).toBe(0);
    expect(result.last_session_at).toBeNull();
  });

  it("classifies ok for newly linked student with no sessions yet", () => {
    const result = computeStudentAlertStatus([], 4, daysAgo(2), NOW);

    expect(result.alert_status).toBe("ok");
    expect(result.sessions_this_week).toBe(0);
    expect(result.last_session_at).toBeNull();
  });

  it("ignores incomplete sessions", () => {
    const result = computeStudentAlertStatus(
      [
        makeSession({ started_at: daysAgo(1), completed_at: null, pain_flag: true, pain_note: "Em andamento" }),
        makeSession({ started_at: daysAgo(6), completed_at: daysAgo(6) }),
      ],
      4,
      daysAgo(30),
      NOW
    );

    expect(result.alert_status).toBe("idle");
    expect(result.sessions_this_week).toBe(1);
    expect(result.latest_pain_note).toBeNull();
    expect(result.last_session_at).toBe(daysAgo(6));
  });

  it("counts only completed sessions within the last 7 days", () => {
    const result = computeStudentAlertStatus(
      [
        makeSession({ started_at: daysAgo(0.5), completed_at: daysAgo(0.5) }),
        makeSession({ started_at: daysAgo(2), completed_at: daysAgo(2) }),
        makeSession({ started_at: daysAgo(6), completed_at: daysAgo(6) }),
        makeSession({ started_at: daysAgo(8), completed_at: daysAgo(8) }),
      ],
      4,
      daysAgo(30),
      NOW
    );

    expect(result.alert_status).toBe("ok");
    expect(result.sessions_this_week).toBe(3);
  });

  it("prioritizes pain over idle even when student also trained >= 4 days ago", () => {
    const result = computeStudentAlertStatus(
      [makeSession({ started_at: daysAgo(5), completed_at: daysAgo(5), pain_flag: true, pain_note: "Lombar" })],
      4,
      daysAgo(30),
      NOW
    );

    expect(result.alert_status).toBe("pain");
    expect(result.latest_pain_note).toBe("Lombar");
  });

  it("sorts students by alert priority pain -> idle -> ok", () => {
    const sorted = sortByAlertPriority([
      { id: "ok", alert_status: "ok", last_session_at: daysAgo(1) },
      { id: "idle", alert_status: "idle", last_session_at: daysAgo(6) },
      { id: "pain", alert_status: "pain", last_session_at: daysAgo(2) },
    ]);

    expect(sorted.map((s) => s.id)).toEqual(["pain", "idle", "ok"]);
  });
});
