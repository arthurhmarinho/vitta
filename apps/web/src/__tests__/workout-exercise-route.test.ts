import { beforeEach, describe, expect, it, vi } from "vitest";
import { NextResponse } from "next/server";
import { PUT } from "@/app/api/v1/workouts/[id]/exercises/[itemId]/route";
import { getAuthenticatedClient, requireCoach } from "@/lib/api/auth";

vi.mock("@/lib/api/auth", () => ({
  getAuthenticatedClient: vi.fn(),
  requireCoach: vi.fn(),
}));

const mockedAuth = vi.mocked(getAuthenticatedClient);
const mockedRequireCoach = vi.mocked(requireCoach);

const WORKOUT_ID = "33333333-3333-4333-8333-333333333333";
const ITEM_ID = "55555555-5555-4555-8555-555555555555";
const VALID = { target_sets: 4, target_reps: 8 };

function put(body: unknown, itemId = ITEM_ID) {
  return PUT(
    new Request("http://localhost/x", { method: "PUT", body: JSON.stringify(body) }),
    { params: Promise.resolve({ id: WORKOUT_ID, itemId }) }
  );
}

function authWith(result: unknown) {
  const query = {
    update: vi.fn(() => query),
    eq: vi.fn(() => query),
    select: () => query,
    maybeSingle: async () => result,
  };
  mockedAuth.mockResolvedValueOnce({ user: { id: "coach-1" }, supabase: { from: () => query } } as never);
  return query;
}

describe("PUT /api/v1/workouts/[id]/exercises/[itemId]", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    mockedRequireCoach.mockResolvedValue(null);
  });

  it("401 sem login", async () => {
    mockedAuth.mockResolvedValueOnce(null);
    expect((await put(VALID)).status).toBe(401);
  });

  it("403 para não coach", async () => {
    authWith(null);
    mockedRequireCoach.mockResolvedValueOnce(NextResponse.json({ ok: false } as never, { status: 403 }));
    expect((await put(VALID)).status).toBe(403);
  });

  it.each([
    ["id inválido", VALID, "abc", "INVALID_ID"],
    ["corpo sem reps", { target_sets: 4 }, ITEM_ID, "VALIDATION_ERROR"],
    ["campo desconhecido", { ...VALID, sort_order: 1 }, ITEM_ID, "VALIDATION_ERROR"],
  ])("400: %s", async (_name, body, itemId, code) => {
    const query = authWith(null);
    const res = await put(body, itemId);
    expect(res.status).toBe(400);
    expect((await res.json()).error.code).toBe(code);
    expect(query.update).not.toHaveBeenCalled();
  });

  it("404 quando a linha não existe mais", async () => {
    authWith({ data: null, error: null });
    const res = await put(VALID);
    expect(res.status).toBe(404);
    expect((await res.json()).error.code).toBe("WORKOUT_EXERCISE_NOT_FOUND");
  });

  it("grava omitidos e nota vazia como null, filtrando por treino", async () => {
    const query = authWith({ data: { id: ITEM_ID }, error: null });
    const res = await put({ ...VALID, notes: "  " });
    expect(res.status).toBe(200);
    expect(query.update).toHaveBeenCalledWith({
      ...VALID,
      target_load_kg: null,
      target_rpe: null,
      rest_seconds: null,
      notes: null,
    });
    expect(query.eq).toHaveBeenCalledWith("id", ITEM_ID);
    expect(query.eq).toHaveBeenCalledWith("workout_id", WORKOUT_ID);
  });
});
