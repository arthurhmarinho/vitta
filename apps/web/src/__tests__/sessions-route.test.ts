import { beforeEach, describe, expect, it, vi } from "vitest";
import { GET } from "@/app/api/v1/sessions/route";
import { POST as SYNC } from "@/app/api/v1/sessions/sync/route";
import { getAuthenticatedClient } from "@/lib/api/auth";

vi.mock("@/lib/api/auth", () => ({
  getAuthenticatedClient: vi.fn(),
}));

const mockedAuth = vi.mocked(getAuthenticatedClient);

const STUDENT_ID = "11111111-1111-4111-8111-111111111111";
const OTHER_STUDENT_ID = "22222222-2222-4222-8222-222222222222";
const SESSION_ID = "33333333-3333-4333-8333-333333333333";
const WORKOUT_ID = "44444444-4444-4444-8444-444444444444";
const EXERCISE_ID = "55555555-5555-4555-8555-555555555555";
const SET_ID = "66666666-6666-4666-8666-666666666666";

function validSyncPayload(overrides?: Record<string, unknown>) {
  return {
    sessions: [
      {
        id: SESSION_ID,
        workout_id: WORKOUT_ID,
        title: "Inferiores A",
        started_at: "2026-12-21T10:00:00.000Z",
        completed_at: "2026-12-21T10:45:00.000Z",
        notes: "Bom ritmo",
        pain_flag: false,
        sets: [
          {
            id: SET_ID,
            exercise_id: EXERCISE_ID,
            set_number: 1,
            load_kg: 40,
            reps: 10,
            rpe: 7,
            performed_at: "2026-12-21T10:05:00.000Z",
          },
        ],
        ...overrides,
      },
    ],
  };
}

describe("/api/v1/sessions route handlers", () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it("POST /sync returns 401 when unauthenticated", async () => {
    mockedAuth.mockResolvedValueOnce(null);
    const res = await SYNC(
      new Request("http://localhost/api/v1/sessions/sync", {
        method: "POST",
        body: JSON.stringify(validSyncPayload()),
      })
    );
    expect(res.status).toBe(401);
  });

  it("POST /sync returns 400 when completed_at is earlier than started_at", async () => {
    mockedAuth.mockResolvedValueOnce({
      user: { id: STUDENT_ID },
      supabase: {},
    } as never);

    const res = await SYNC(
      new Request("http://localhost/api/v1/sessions/sync", {
        method: "POST",
        body: JSON.stringify(
          validSyncPayload({
            started_at: "2026-12-21T10:45:00.000Z",
            completed_at: "2026-12-21T10:00:00.000Z",
          })
        ),
      })
    );

    expect(res.status).toBe(400);
    const body = await res.json();
    expect(body.error.code).toBe("VALIDATION_ERROR");
  });

  it("POST /sync returns 400 when sets list is empty", async () => {
    mockedAuth.mockResolvedValueOnce({
      user: { id: STUDENT_ID },
      supabase: {},
    } as never);

    const res = await SYNC(
      new Request("http://localhost/api/v1/sessions/sync", {
        method: "POST",
        body: JSON.stringify(validSyncPayload({ sets: [] })),
      })
    );

    expect(res.status).toBe(400);
    const body = await res.json();
    expect(body.error.code).toBe("VALIDATION_ERROR");
  });

  it("POST /sync forces student_id from auth context and upserts idempotently", async () => {
    const upsertSessions = vi.fn().mockResolvedValue({ error: null });
    const upsertSets = vi.fn().mockResolvedValue({ error: null });

    const supabase = {
      from: vi.fn((table: string) => {
        if (table === "workout_sessions") {
          return { upsert: upsertSessions };
        }
        return { upsert: upsertSets };
      }),
    };

    mockedAuth.mockResolvedValue({
      user: { id: STUDENT_ID },
      supabase,
    } as never);

    const payload = validSyncPayload({ student_id: OTHER_STUDENT_ID });

    const first = await SYNC(
      new Request("http://localhost/api/v1/sessions/sync", {
        method: "POST",
        body: JSON.stringify(payload),
      })
    );
    const second = await SYNC(
      new Request("http://localhost/api/v1/sessions/sync", {
        method: "POST",
        body: JSON.stringify(payload),
      })
    );

    expect(first.status).toBe(200);
    expect(second.status).toBe(200);
    expect(await first.json()).toEqual({ ok: true, data: { synced_ids: [SESSION_ID] } });
    expect(await second.json()).toEqual({ ok: true, data: { synced_ids: [SESSION_ID] } });

    expect(upsertSessions).toHaveBeenCalledTimes(2);
    expect(upsertSessions).toHaveBeenNthCalledWith(
      1,
      [
        expect.objectContaining({
          id: SESSION_ID,
          student_id: STUDENT_ID,
          workout_id: WORKOUT_ID,
          title: "Inferiores A",
        }),
      ],
      { onConflict: "id" }
    );
    expect(upsertSets).toHaveBeenCalledTimes(2);
    expect(upsertSets).toHaveBeenNthCalledWith(
      1,
      [
        expect.objectContaining({
          id: SET_ID,
          session_id: SESSION_ID,
          exercise_id: EXERCISE_ID,
          load_kg: 40,
          reps: 10,
          rpe: 7,
        }),
      ],
      { onConflict: "id" }
    );
  });

  it("GET returns 401 when unauthenticated", async () => {
    mockedAuth.mockResolvedValueOnce(null);
    const res = await GET(new Request("http://localhost/api/v1/sessions"));
    expect(res.status).toBe(401);
  });

  it("GET returns 400 for invalid query parameters", async () => {
    mockedAuth.mockResolvedValueOnce({
      user: { id: STUDENT_ID },
      supabase: {},
    } as never);

    const res = await GET(
      new Request("http://localhost/api/v1/sessions?limit=999&student_id=invalid")
    );
    expect(res.status).toBe(400);
    const body = await res.json();
    expect(body.error.code).toBe("VALIDATION_ERROR");
  });

  it("GET returns sessions with sets when include_sets=true", async () => {
    const sessionRow = {
      id: SESSION_ID,
      student_id: STUDENT_ID,
      workout_id: WORKOUT_ID,
      title: "Inferiores A",
      started_at: "2026-12-21T10:00:00.000Z",
      completed_at: "2026-12-21T10:45:00.000Z",
      notes: null,
      pain_flag: false,
      pain_note: null,
      created_at: "2026-12-21T10:45:00.000Z",
      updated_at: "2026-12-21T10:45:00.000Z",
    };
    const setRow = {
      id: SET_ID,
      session_id: SESSION_ID,
      exercise_id: EXERCISE_ID,
      set_number: 1,
      load_kg: 40,
      reps: 10,
      rpe: 7,
      notes: null,
      performed_at: "2026-12-21T10:05:00.000Z",
      created_at: "2026-12-21T10:45:00.000Z",
      updated_at: "2026-12-21T10:45:00.000Z",
    };

    const eqMock = vi.fn().mockResolvedValue({ data: [sessionRow], error: null });
    const limitMock = vi.fn().mockReturnValue({ eq: eqMock });
    const orderSessionsMock = vi.fn().mockReturnValue({ limit: limitMock });

    const orderSetsMock = vi.fn().mockResolvedValue({ data: [setRow], error: null });
    const inSetsMock = vi.fn().mockReturnValue({ order: orderSetsMock });

    const supabase = {
      from: vi.fn((table: string) => {
        if (table === "workout_sessions") {
          return {
            select: vi.fn().mockReturnValue({ order: orderSessionsMock }),
          };
        }
        return {
          select: vi.fn().mockReturnValue({ in: inSetsMock }),
        };
      }),
    };

    mockedAuth.mockResolvedValueOnce({
      user: { id: STUDENT_ID },
      supabase,
    } as never);

    const res = await GET(
      new Request(
        `http://localhost/api/v1/sessions?limit=10&student_id=${STUDENT_ID}&include_sets=true`
      )
    );

    expect(res.status).toBe(200);
    const body = await res.json();
    expect(body).toEqual({
      ok: true,
      data: {
        sessions: [{ ...sessionRow, sets: [setRow] }],
      },
    });
    expect(limitMock).toHaveBeenCalledWith(10);
    expect(eqMock).toHaveBeenCalledWith("student_id", STUDENT_ID);
    expect(inSetsMock).toHaveBeenCalledWith("session_id", [SESSION_ID]);
  });
});
