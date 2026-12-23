import { beforeEach, describe, expect, it, vi } from "vitest";
import { NextResponse } from "next/server";
import { GET, POST } from "@/app/api/v1/exercises/route";
import { DELETE } from "@/app/api/v1/exercises/[id]/route";
import { getAuthenticatedClient, requireCoach } from "@/lib/api/auth";

vi.mock("@/lib/api/auth", () => ({
  getAuthenticatedClient: vi.fn(),
  requireCoach: vi.fn(),
}));

const mockedAuth = vi.mocked(getAuthenticatedClient);
const mockedRequireCoach = vi.mocked(requireCoach);

const EX_ID = "22222222-2222-4222-8222-222222222222";

describe("/api/v1/exercises route handlers", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    mockedRequireCoach.mockResolvedValue(null);
  });

  it("GET returns 401 when unauthenticated", async () => {
    mockedAuth.mockResolvedValueOnce(null);
    const res = await GET(new Request("http://localhost/api/v1/exercises"));
    expect(res.status).toBe(401);
  });

  it("GET returns exercises list", async () => {
    const sample = [
      { id: EX_ID, coach_id: null, name: "Agachamento livre", muscle_group: "Quadríceps" },
    ];
    const query = {
      order: vi.fn().mockReturnThis(),
      ilike: vi.fn().mockReturnThis(),
      eq: vi.fn().mockReturnThis(),
      or: vi.fn().mockReturnThis(),
      maybeSingle: async () => ({ data: { role: "coach" }, error: null }),
      then: (resolve: (value: unknown) => unknown) =>
        Promise.resolve({ data: sample, error: null }).then(resolve),
    };

    mockedAuth.mockResolvedValueOnce({
      user: { id: "coach-1" },
      supabase: {
        from: vi.fn().mockReturnValue({
          select: vi.fn().mockReturnValue(query),
        }),
      },
    } as never);

    const res = await GET(
      new Request("http://localhost/api/v1/exercises?q=Agachamento&muscle_group=Quadr%C3%ADceps")
    );
    expect(res.status).toBe(200);
    const body = await res.json();
    expect(body.data.exercises).toEqual(sample);
    expect(query.or).toHaveBeenCalledWith("coach_id.is.null,coach_id.eq.coach-1");
  });

  it("POST returns 403 when user is not coach", async () => {
    mockedAuth.mockResolvedValueOnce({
      user: { id: "student-1" },
      supabase: {},
    } as never);
    mockedRequireCoach.mockResolvedValueOnce(
      NextResponse.json(
        { ok: false, error: { code: "FORBIDDEN", message: "Ação permitida apenas para coaches." } },
        { status: 403 }
      )
    );

    const res = await POST(
      new Request("http://localhost/api/v1/exercises", {
        method: "POST",
        body: JSON.stringify({ name: "Rosca", muscle_group: "Bíceps" }),
      })
    );
    expect(res.status).toBe(403);
  });

  it("POST returns 409 EXERCISE_EXISTS on duplicate name (23505)", async () => {
    mockedAuth.mockResolvedValueOnce({
      user: { id: "coach-1" },
      supabase: {
        from: vi.fn().mockReturnValue({
          insert: vi.fn().mockReturnValue({
            select: vi.fn().mockReturnValue({
              single: vi.fn().mockResolvedValue({
                data: null,
                error: { code: "23505", message: "duplicate" },
              }),
            }),
          }),
        }),
      },
    } as never);

    const res = await POST(
      new Request("http://localhost/api/v1/exercises", {
        method: "POST",
        body: JSON.stringify({ name: "Rosca direta", muscle_group: "Bíceps" }),
      })
    );
    expect(res.status).toBe(409);
    const body = await res.json();
    expect(body.error.code).toBe("EXERCISE_EXISTS");
  });

  it("DELETE returns 409 EXERCISE_IN_USE on FK restriction (23503)", async () => {
    mockedAuth.mockResolvedValueOnce({
      user: { id: "coach-1" },
      supabase: {
        from: vi.fn().mockReturnValue({
          delete: vi.fn().mockReturnValue({
            eq: vi.fn().mockReturnValue({
              eq: vi.fn().mockReturnValue({
                select: vi.fn().mockReturnValue({
                  maybeSingle: vi.fn().mockResolvedValue({
                    data: null,
                    error: { code: "23503", message: "fk violation" },
                  }),
                }),
              }),
            }),
          }),
        }),
      },
    } as never);

    const res = await DELETE(
      new Request(`http://localhost/api/v1/exercises/${EX_ID}`, { method: "DELETE" }),
      { params: Promise.resolve({ id: EX_ID }) }
    );
    expect(res.status).toBe(409);
    const body = await res.json();
    expect(body.error.code).toBe("EXERCISE_IN_USE");
  });
});
