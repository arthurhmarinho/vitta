import { beforeEach, describe, expect, it, vi } from "vitest";
import { NextResponse } from "next/server";
import { GET, POST } from "@/app/api/v1/workouts/route";
import { PATCH } from "@/app/api/v1/workouts/[id]/route";
import { POST as ASSIGN } from "@/app/api/v1/workouts/[id]/assign/route";
import { getAuthenticatedClient, requireCoach } from "@/lib/api/auth";

vi.mock("@/lib/api/auth", () => ({
  getAuthenticatedClient: vi.fn(),
  requireCoach: vi.fn(),
}));

const mockedAuth = vi.mocked(getAuthenticatedClient);
const mockedRequireCoach = vi.mocked(requireCoach);

const WORKOUT_ID = "33333333-3333-4333-8333-333333333333";
const STUDENT_ID = "44444444-4444-4444-8444-444444444444";
const EXERCISE_ID = "55555555-5555-4555-8555-555555555555";

describe("/api/v1/workouts route handlers", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    mockedRequireCoach.mockResolvedValue(null);
  });

  it("GET returns 401 when unauthenticated", async () => {
    mockedAuth.mockResolvedValueOnce(null);
    const res = await GET(new Request("http://localhost/api/v1/workouts"));
    expect(res.status).toBe(401);
  });

  it("GET returns empty list for student with no active workouts", async () => {
    const supabase = {
      from: vi.fn((table: string) => {
        if (table === "profiles") {
          return {
            select: vi.fn().mockReturnValue({
              eq: vi.fn().mockReturnValue({
                maybeSingle: vi.fn().mockResolvedValue({
                  data: { role: "student" },
                  error: null,
                }),
              }),
            }),
          };
        }
        return {
          select: vi.fn().mockReturnValue({
            eq: vi.fn().mockReturnValue({
              eq: vi.fn().mockReturnValue({
                order: vi.fn().mockReturnValue({
                  order: vi.fn().mockResolvedValue({ data: [], error: null }),
                }),
              }),
            }),
          }),
        };
      }),
    };

    mockedAuth.mockResolvedValueOnce({
      user: { id: STUDENT_ID },
      supabase,
    } as never);

    const res = await GET(new Request("http://localhost/api/v1/workouts"));
    expect(res.status).toBe(200);
    const body = await res.json();
    expect(body).toEqual({ ok: true, data: { workouts: [] } });
  });

  it("POST returns 403 when caller is not coach", async () => {
    mockedAuth.mockResolvedValueOnce({
      user: { id: STUDENT_ID },
      supabase: {},
    } as never);
    mockedRequireCoach.mockResolvedValueOnce(
      NextResponse.json(
        { ok: false, error: { code: "FORBIDDEN", message: "Ação permitida apenas para coaches." } },
        { status: 403 }
      )
    );

    const res = await POST(
      new Request("http://localhost/api/v1/workouts", {
        method: "POST",
        body: JSON.stringify({
          title: "Inferiores A",
          exercises: [{ exercise_id: EXERCISE_ID, target_sets: 4, target_reps: 8 }],
        }),
      })
    );
    expect(res.status).toBe(403);
  });

  it("POST validates empty exercises list with 400", async () => {
    mockedAuth.mockResolvedValueOnce({
      user: { id: "coach-1" },
      supabase: {},
    } as never);

    const res = await POST(
      new Request("http://localhost/api/v1/workouts", {
        method: "POST",
        body: JSON.stringify({ title: "Sem exercícios", exercises: [] }),
      })
    );
    expect(res.status).toBe(400);
    const body = await res.json();
    expect(body.error.code).toBe("VALIDATION_ERROR");
  });

  it("POST cleans up created workout if workout_exercises insert fails", async () => {
    const deleteEqCoach = vi.fn().mockResolvedValue({ data: null, error: null });
    const deleteEqId = vi.fn().mockReturnValue({ eq: deleteEqCoach });
    const deleteMock = vi.fn().mockReturnValue({ eq: deleteEqId });

    const createdWorkout = {
      id: WORKOUT_ID,
      coach_id: "coach-1",
      student_id: null,
      title: "Inferiores A",
      coach_note: null,
      estimated_minutes: 50,
      sort_order: 0,
      is_active: true,
      created_at: "2026-12-21T00:00:00.000Z",
      updated_at: "2026-12-21T00:00:00.000Z",
    };

    const supabase = {
      from: vi.fn((table: string) => {
        if (table === "workouts") {
          return {
            insert: vi.fn().mockReturnValue({
              select: vi.fn().mockReturnValue({
                single: vi.fn().mockResolvedValue({ data: createdWorkout, error: null }),
              }),
            }),
            delete: deleteMock,
          };
        }
        return {
          insert: vi.fn().mockResolvedValue({
            data: null,
            error: { code: "23503", message: "invalid exercise" },
          }),
        };
      }),
    };

    mockedAuth.mockResolvedValueOnce({
      user: { id: "coach-1" },
      supabase,
    } as never);

    const res = await POST(
      new Request("http://localhost/api/v1/workouts", {
        method: "POST",
        body: JSON.stringify({
          title: "Inferiores A",
          exercises: [{ exercise_id: EXERCISE_ID, target_sets: 4, target_reps: 8 }],
        }),
      })
    );

    expect(res.status).toBe(400);
    const body = await res.json();
    expect(body.error.code).toBe("INVALID_EXERCISE");
    expect(deleteMock).toHaveBeenCalledTimes(1);
    expect(deleteEqId).toHaveBeenCalledWith("id", WORKOUT_ID);
  });

  it("POST /assign returns 404 when source workout does not exist", async () => {
    const supabase = {
      from: vi.fn().mockReturnValue({
        select: vi.fn().mockReturnValue({
          eq: vi.fn().mockReturnValue({
            eq: vi.fn().mockReturnValue({
              maybeSingle: vi.fn().mockResolvedValue({ data: null, error: null }),
            }),
          }),
        }),
      }),
    };

    mockedAuth.mockResolvedValueOnce({
      user: { id: "coach-1" },
      supabase,
    } as never);

    const res = await ASSIGN(
      new Request(`http://localhost/api/v1/workouts/${WORKOUT_ID}/assign`, {
        method: "POST",
        body: JSON.stringify({ student_id: STUDENT_ID }),
      }),
      { params: Promise.resolve({ id: WORKOUT_ID }) }
    );
    expect(res.status).toBe(404);
    const body = await res.json();
    expect(body.error.code).toBe("WORKOUT_NOT_FOUND");
  });

  describe("PATCH exercises", () => {
    async function patchWith(insertError: unknown, deleteError: unknown = null) {
      const deleted: string[][] = [];
      const supabase = {
        from: (table: string) => {
          if (table === "workouts") {
            const query = {
              select: () => query,
              eq: () => query,
              maybeSingle: async () => ({ data: { id: WORKOUT_ID }, error: null }),
            };
            return query;
          }
          if (table === "exercises") {
            return { select: () => ({ in: async () => ({ data: [{ id: EXERCISE_ID }], error: null }) }) };
          }
          return {
            select: () => ({
              eq: async () => ({ data: [{ id: "old-1" }], error: null }),
              in: () => {
                const query = { order: () => query, range: async () => ({ data: [], error: null }) };
                return query;
              },
            }),
            insert: () => ({
              select: async () => ({ data: insertError ? null : [{ id: "new-1" }], error: insertError }),
            }),
            delete: () => ({
              in: async (_column: string, ids: string[]) => {
                deleted.push(ids);
                return { error: deleted.length === 1 ? deleteError : null };
              },
            }),
          };
        },
      };
      mockedAuth.mockResolvedValueOnce({ user: { id: "coach-1" }, supabase } as never);
      const res = await PATCH(
        new Request("http://localhost/x", {
          method: "PATCH",
          body: JSON.stringify({
            exercises: [{ exercise_id: EXERCISE_ID, target_sets: 4, target_reps: 8 }],
          }),
        }),
        { params: Promise.resolve({ id: WORKOUT_ID }) }
      );
      return { res, deleted };
    }

    it("não apaga nada se a inserção falhar", async () => {
      const { res, deleted } = await patchWith({ code: "XX000" });
      expect(res.status).toBe(500);
      expect(deleted).toEqual([]);
    });

    it("apaga só os antigos no sucesso", async () => {
      const { res, deleted } = await patchWith(null);
      expect(res.status).toBe(200);
      expect(deleted).toEqual([["old-1"]]);
    });

    it("remove os novos se não conseguir apagar os antigos", async () => {
      const { res, deleted } = await patchWith(null, { message: "boom" });
      expect(res.status).toBe(500);
      expect(deleted).toEqual([["old-1"], ["new-1"]]);
    });
  });
});
