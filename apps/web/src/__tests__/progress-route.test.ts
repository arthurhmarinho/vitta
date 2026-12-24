import { beforeEach, describe, expect, it, vi } from "vitest";
import { GET } from "@/app/api/v1/progress/route";
import { getAuthenticatedClient } from "@/lib/api/auth";

vi.mock("@/lib/api/auth", () => ({
  getAuthenticatedClient: vi.fn(),
}));

const mockedAuth = vi.mocked(getAuthenticatedClient);

const COACH_ID = "11111111-1111-4111-8111-111111111111";
const STUDENT_ID = "22222222-2222-4222-8222-222222222222";
const OTHER_STUDENT_ID = "33333333-3333-4333-8333-333333333333";
const SESSION_1 = "44444444-4444-4444-8444-444444444444";
const SESSION_2 = "55555555-5555-4555-8555-555555555555";
const EXERCISE_ID = "66666666-6666-4666-8666-666666666666";

/** order() e range() encadeiam; o resultado sai no await. */
function chain(result: unknown) {
  const query = {
    order: () => query,
    range: () => query,
    then: (resolve: (value: unknown) => unknown) => Promise.resolve(result).then(resolve),
  };
  return query;
}

describe("GET /api/v1/progress", () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it("returns 401 when unauthenticated", async () => {
    mockedAuth.mockResolvedValueOnce(null);
    const res = await GET(new Request("http://localhost/api/v1/progress"));
    expect(res.status).toBe(401);
  });

  it("returns 400 for invalid weeks query param", async () => {
    mockedAuth.mockResolvedValueOnce({
      user: { id: STUDENT_ID },
      supabase: {},
    } as never);

    const res = await GET(new Request("http://localhost/api/v1/progress?weeks=2"));
    expect(res.status).toBe(400);
    const body = await res.json();
    expect(body.error.code).toBe("VALIDATION_ERROR");
  });

  it("returns 403 when student tries to query another student_id", async () => {
    const supabase = {
      from: vi.fn((table: string) => {
        if (table === "profiles") {
          return {
            select: () => ({
              eq: () => ({
                maybeSingle: async () => ({
                  data: {
                    id: STUDENT_ID,
                    role: "student",
                    full_name: "Marina",
                    handle: "marina",
                    avatar_url: null,
                  },
                  error: null,
                }),
              }),
            }),
          };
        }
        return {};
      }),
    };

    mockedAuth.mockResolvedValueOnce({
      user: { id: STUDENT_ID },
      supabase,
    } as never);

    const res = await GET(
      new Request(`http://localhost/api/v1/progress?student_id=${OTHER_STUDENT_ID}`)
    );
    expect(res.status).toBe(403);
    const body = await res.json();
    expect(body.error.code).toBe("FORBIDDEN");
  });

  it("returns 400 MISSING_STUDENT_ID when coach omits student_id", async () => {
    const supabase = {
      from: vi.fn(() => ({
        select: () => ({
          eq: () => ({
            maybeSingle: async () => ({
              data: {
                id: COACH_ID,
                role: "coach",
                full_name: "Coach",
                handle: "coach",
                avatar_url: null,
              },
              error: null,
            }),
          }),
        }),
      })),
    };

    mockedAuth.mockResolvedValueOnce({
      user: { id: COACH_ID },
      supabase,
    } as never);

    const res = await GET(new Request("http://localhost/api/v1/progress"));
    expect(res.status).toBe(400);
    const body = await res.json();
    expect(body.error.code).toBe("MISSING_STUDENT_ID");
  });

  it("returns 403 STUDENT_NOT_LINKED when coach queries unlinked student", async () => {
    const supabase = {
      from: vi.fn((table: string) => {
        if (table === "profiles") {
          return {
            select: () => ({
              eq: () => ({
                maybeSingle: async () => ({
                  data: {
                    id: COACH_ID,
                    role: "coach",
                    full_name: "Coach",
                    handle: "coach",
                    avatar_url: null,
                  },
                  error: null,
                }),
              }),
            }),
          };
        }
        if (table === "coach_students") {
          return {
            select: () => ({
              eq: () => ({
                eq: () => ({
                  eq: () => ({
                    maybeSingle: async () => ({ data: null, error: null }),
                  }),
                }),
              }),
            }),
          };
        }
        return {};
      }),
    };

    mockedAuth.mockResolvedValueOnce({
      user: { id: COACH_ID },
      supabase,
    } as never);

    const res = await GET(
      new Request(`http://localhost/api/v1/progress?student_id=${STUDENT_ID}`)
    );
    expect(res.status).toBe(403);
    const body = await res.json();
    expect(body.error.code).toBe("STUDENT_NOT_LINKED");
  });

  it("returns 200 with aggregated progress for linked coach", async () => {
    let profileCall = 0;
    const supabase = {
      from: vi.fn((table: string) => {
        if (table === "profiles") {
          return {
            select: () => ({
              eq: () => ({
                maybeSingle: async () => {
                  profileCall += 1;
                  if (profileCall === 1) {
                    return {
                      data: {
                        id: COACH_ID,
                        role: "coach",
                        full_name: "Coach",
                        handle: "coach",
                        avatar_url: null,
                      },
                      error: null,
                    };
                  }
                  return {
                    data: {
                      id: STUDENT_ID,
                      full_name: "Marina Silva",
                      handle: "marina",
                      avatar_url: null,
                    },
                    error: null,
                  };
                },
              }),
            }),
          };
        }
        if (table === "coach_students") {
          return {
            select: () => ({
              eq: () => ({
                eq: () => ({
                  eq: () => ({
                    maybeSingle: async () => ({
                      data: { weekly_goal: 4, status: "active" },
                      error: null,
                    }),
                  }),
                }),
              }),
            }),
          };
        }
        if (table === "workout_sessions") {
          return {
            select: () => ({
              eq: () => ({
                not: () => ({
                  gte: () => chain({
                      data: [
                        {
                          id: SESSION_1,
                          student_id: STUDENT_ID,
                          workout_id: null,
                          title: "Inferiores A",
                          started_at: "2026-12-10T10:00:00.000Z",
                          completed_at: "2026-12-10T10:45:00.000Z",
                          notes: null,
                          pain_flag: false,
                          pain_note: null,
                          created_at: "2026-12-10T10:45:00.000Z",
                          updated_at: "2026-12-10T10:45:00.000Z",
                        },
                        {
                          id: SESSION_2,
                          student_id: STUDENT_ID,
                          workout_id: null,
                          title: "Inferiores B",
                          started_at: "2026-12-17T10:00:00.000Z",
                          completed_at: "2026-12-17T10:45:00.000Z",
                          notes: null,
                          pain_flag: false,
                          pain_note: null,
                          created_at: "2026-12-17T10:45:00.000Z",
                          updated_at: "2026-12-17T10:45:00.000Z",
                        },
                      ],
                      error: null,
                  }),
                }),
              }),
            }),
          };
        }
        if (table === "session_sets") {
          return {
            select: () => ({
              in: () => chain({
                  data: [
                    {
                      id: "s1",
                      session_id: SESSION_1,
                      exercise_id: EXERCISE_ID,
                      set_number: 1,
                      load_kg: 50,
                      reps: 10,
                      rpe: 7,
                      notes: null,
                      performed_at: "2026-12-10T10:10:00.000Z",
                      created_at: "2026-12-10T10:45:00.000Z",
                      updated_at: "2026-12-10T10:45:00.000Z",
                    },
                    {
                      id: "s2",
                      session_id: SESSION_2,
                      exercise_id: EXERCISE_ID,
                      set_number: 1,
                      load_kg: 55,
                      reps: 8,
                      rpe: 8,
                      notes: "Boa execução",
                      performed_at: "2026-12-17T10:10:00.000Z",
                      created_at: "2026-12-17T10:45:00.000Z",
                      updated_at: "2026-12-17T10:45:00.000Z",
                    },
                  ],
                  error: null,
              }),
            }),
          };
        }
        return {
          select: () => ({
            in: async () => ({
              data: [
                {
                  id: EXERCISE_ID,
                  name: "Agachamento livre",
                  muscle_group: "Pernas",
                },
              ],
              error: null,
            }),
          }),
        };
      }),
    };

    mockedAuth.mockResolvedValueOnce({
      user: { id: COACH_ID },
      supabase,
    } as never);

    const res = await GET(
      new Request(`http://localhost/api/v1/progress?student_id=${STUDENT_ID}&weeks=8`)
    );
    expect(res.status).toBe(200);
    const body = await res.json();
    expect(body.ok).toBe(true);
    expect(body.data.student.full_name).toBe("Marina Silva");
    expect(body.data.exercises).toHaveLength(1);
    expect(body.data.exercises[0].delta_kg).toBe(5);
    expect(body.data.exercises[0].suggested_next_load_kg).toBe(57.5);
    expect(body.data.consistency.target_sessions).toBe(16);
    expect(body.data.recent_alerts).toEqual([]);
    expect(body.data.summary).toEqual({ sessions_count: 2, avg_rpe: 7.5, progress_pct: 10 });
    expect(body.data.workouts.map((w: { title: string }) => w.title)).toEqual([
      "Inferiores B",
      "Inferiores A",
    ]);
  });
});
