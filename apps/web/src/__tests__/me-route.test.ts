import { beforeEach, describe, expect, it, vi } from "vitest";
import { GET, PATCH } from "@/app/api/v1/me/route";
import { getAuthenticatedClient } from "@/lib/api/auth";

vi.mock("@/lib/api/auth", () => ({
  getAuthenticatedClient: vi.fn(),
}));

const mockedAuth = vi.mocked(getAuthenticatedClient);

const sampleProfile = {
  id: "user-1",
  role: "student" as const,
  full_name: "Marina Souza",
  handle: "marina",
  avatar_url: null,
  created_at: "2026-12-21T00:00:00.000Z",
  updated_at: "2026-12-21T00:00:00.000Z",
};

function makeSelectSupabase(
  result: { data: unknown; error: unknown },
  link: { data: unknown; error: unknown } = { data: null, error: null },
  coachProfile: { data: unknown; error: unknown } = { data: null, error: null }
) {
  let profileCalls = 0;
  return {
    from: vi.fn((table: string) => {
      const chain = {
        select: () => chain,
        eq: () => chain,
        order: () => chain,
        limit: () => chain,
        maybeSingle: async () => {
          if (table === "coach_students") return link;
          profileCalls += 1;
          return profileCalls === 1 ? result : coachProfile;
        },
      };
      return chain;
    }),
  };
}

function makeUpdateSupabase(result: { data: unknown; error: unknown }) {
  return {
    from: vi.fn().mockReturnValue({
      update: vi.fn().mockReturnValue({
        eq: vi.fn().mockReturnValue({
          select: vi.fn().mockReturnValue({
            maybeSingle: vi.fn().mockResolvedValue(result),
          }),
        }),
      }),
    }),
  };
}

describe("/api/v1/me route handlers", () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it("GET returns 401 when unauthenticated", async () => {
    mockedAuth.mockResolvedValueOnce(null);

    const res = await GET(new Request("http://localhost/api/v1/me"));
    expect(res.status).toBe(401);
    const body = await res.json();
    expect(body.error.code).toBe("UNAUTHORIZED");
  });

  it("GET returns 200 with user and profile", async () => {
    mockedAuth.mockResolvedValueOnce({
      user: { id: "user-1", email: "marina@vitta.app" },
      supabase: makeSelectSupabase({ data: sampleProfile, error: null }),
    } as never);

    const res = await GET(new Request("http://localhost/api/v1/me"));
    expect(res.status).toBe(200);
    const body = await res.json();
    expect(body).toEqual({
      ok: true,
      data: {
        user: { id: "user-1", email: "marina@vitta.app" },
        profile: sampleProfile,
        weekly_goal: null,
        coach: null,
      },
    });
  });

  async function getAs(
    role: "student" | "coach",
    link: { data: unknown; error: unknown },
    coachProfile?: { data: unknown; error: unknown }
  ) {
    const supabase = makeSelectSupabase(
      { data: { ...sampleProfile, role }, error: null },
      link,
      coachProfile
    );
    mockedAuth.mockResolvedValueOnce({
      user: { id: "user-1", email: "marina@vitta.app" },
      supabase,
    } as never);
    const res = await GET(new Request("http://localhost/api/v1/me"));
    return { res, body: await res.json(), supabase };
  }

  it("GET returns the coach-defined weekly_goal for a linked student", async () => {
    const { body } = await getAs("student", { data: { weekly_goal: 3 }, error: null });
    expect(body.data.weekly_goal).toBe(3);
  });

  it("GET returns weekly_goal null for a student without coach", async () => {
    const { body } = await getAs("student", { data: null, error: null });
    expect(body.data.weekly_goal).toBeNull();
  });

  it("GET returns weekly_goal null for a coach without querying links", async () => {
    const { body, supabase } = await getAs("coach", { data: null, error: null });
    expect(body.data.weekly_goal).toBeNull();
    expect(supabase.from).not.toHaveBeenCalledWith("coach_students");
  });

  it("GET returns 500 when the link query fails", async () => {
    const { res } = await getAs("student", { data: null, error: { message: "boom" } });
    expect(res.status).toBe(500);
  });

  const activeLink = { data: { weekly_goal: 3, coach_id: "coach-1" }, error: null };

  it("GET returns only the four coach fields for a linked student", async () => {
    const coach = { id: "coach-1", full_name: "Rafa", handle: null, avatar_url: null };
    const { body } = await getAs("student", activeLink, {
      data: { ...coach, role: "coach" },
      error: null,
    });
    expect(body.data.coach).toEqual(coach);
    expect(body.data.weekly_goal).toBe(3);
  });

  it("GET returns coach null for a student without coach", async () => {
    const { body } = await getAs("student", { data: null, error: null });
    expect(body.data.coach).toBeNull();
  });

  it("GET returns 500 when the coach profile query fails", async () => {
    const { res } = await getAs("student", activeLink, { data: null, error: { message: "boom" } });
    expect(res.status).toBe(500);
  });

  it("PATCH returns 400 on invalid payload or role injection", async () => {
    mockedAuth.mockResolvedValueOnce({
      user: { id: "user-1", email: "marina@vitta.app" },
      supabase: makeUpdateSupabase({ data: sampleProfile, error: null }),
    } as never);

    const res = await PATCH(
      new Request("http://localhost/api/v1/me", {
        method: "PATCH",
        body: JSON.stringify({ role: "coach" }),
      })
    );
    expect(res.status).toBe(400);
    const body = await res.json();
    expect(body.error.code).toBe("VALIDATION_ERROR");
  });

  it("PATCH returns 409 HANDLE_TAKEN on unique violation 23505", async () => {
    mockedAuth.mockResolvedValueOnce({
      user: { id: "user-1", email: "marina@vitta.app" },
      supabase: makeUpdateSupabase({
        data: null,
        error: { code: "23505", message: "duplicate key" },
      }),
    } as never);

    const res = await PATCH(
      new Request("http://localhost/api/v1/me", {
        method: "PATCH",
        body: JSON.stringify({ handle: "marina" }),
      })
    );
    expect(res.status).toBe(409);
    const body = await res.json();
    expect(body.error.code).toBe("HANDLE_TAKEN");
  });

  it("PATCH returns 200 with updated profile", async () => {
    const updated = { ...sampleProfile, full_name: "Marina S." };
    mockedAuth.mockResolvedValueOnce({
      user: { id: "user-1", email: "marina@vitta.app" },
      supabase: makeUpdateSupabase({ data: updated, error: null }),
    } as never);

    const res = await PATCH(
      new Request("http://localhost/api/v1/me", {
        method: "PATCH",
        body: JSON.stringify({ full_name: "Marina S." }),
      })
    );
    expect(res.status).toBe(200);
    const body = await res.json();
    expect(body).toEqual({
      ok: true,
      data: { profile: updated },
    });
  });

  it("PATCH accepts https avatar_url and rejects http avatar_url", async () => {
    const avatarUrl =
      "https://neezmrcznltmraphosrf.supabase.co/storage/v1/object/public/avatars/user-1/avatar.png";
    const updated = { ...sampleProfile, avatar_url: avatarUrl };

    mockedAuth.mockResolvedValueOnce({
      user: { id: "user-1", email: "marina@vitta.app" },
      supabase: makeUpdateSupabase({ data: updated, error: null }),
    } as never);

    const okRes = await PATCH(
      new Request("http://localhost/api/v1/me", {
        method: "PATCH",
        body: JSON.stringify({ avatar_url: avatarUrl }),
      })
    );
    expect(okRes.status).toBe(200);
    await expect(okRes.json()).resolves.toEqual({
      ok: true,
      data: { profile: updated },
    });

    mockedAuth.mockResolvedValueOnce({
      user: { id: "user-1", email: "marina@vitta.app" },
      supabase: makeUpdateSupabase({ data: updated, error: null }),
    } as never);

    const badRes = await PATCH(
      new Request("http://localhost/api/v1/me", {
        method: "PATCH",
        body: JSON.stringify({ avatar_url: "http://example.com/a.png" }),
      })
    );
    expect(badRes.status).toBe(400);
    const badBody = await badRes.json();
    expect(badBody.error.code).toBe("VALIDATION_ERROR");
  });
});
