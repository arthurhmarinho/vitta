import { beforeEach, describe, expect, it, vi } from "vitest";
import { GET, POST } from "@/app/api/v1/invites/route";
import { DELETE } from "@/app/api/v1/invites/[id]/route";
import { POST as REDEEM } from "@/app/api/v1/invites/redeem/route";
import { getAuthenticatedClient, requireCoach } from "@/lib/api/auth";

vi.mock("@/lib/api/auth", () => ({
  getAuthenticatedClient: vi.fn(),
  requireCoach: vi.fn(),
}));

const mockedAuth = vi.mocked(getAuthenticatedClient);
const mockedRequireCoach = vi.mocked(requireCoach);

const INVITE_ID = "11111111-1111-4111-8111-111111111111";

describe("/api/v1/invites route handlers", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    mockedRequireCoach.mockResolvedValue(null);
  });

  it("GET returns 401 when unauthenticated", async () => {
    mockedAuth.mockResolvedValueOnce(null);
    const res = await GET(new Request("http://localhost/api/v1/invites"));
    expect(res.status).toBe(401);
  });

  it("POST creates invite for coach", async () => {
    const invite = {
      id: INVITE_ID,
      coach_id: "coach-1",
      code: "ABCD2345",
      expires_at: "2026-12-28T00:00:00.000Z",
      max_uses: 3,
      uses_count: 0,
      created_at: "2026-12-21T00:00:00.000Z",
    };

    const supabase = {
      from: vi.fn().mockReturnValue({
        insert: vi.fn().mockReturnValue({
          select: vi.fn().mockReturnValue({
            single: vi.fn().mockResolvedValue({ data: invite, error: null }),
          }),
        }),
      }),
    };

    mockedAuth.mockResolvedValueOnce({
      user: { id: "coach-1" },
      supabase,
    } as never);

    const res = await POST(
      new Request("http://localhost/api/v1/invites", {
        method: "POST",
        body: JSON.stringify({ expires_in_days: 7, max_uses: 3 }),
      })
    );

    expect(res.status).toBe(201);
    const body = await res.json();
    expect(body.ok).toBe(true);
    expect(body.data.invite).toEqual(invite);
  });

  it("DELETE returns 400 on invalid UUID", async () => {
    mockedAuth.mockResolvedValueOnce({
      user: { id: "coach-1" },
      supabase: {},
    } as never);

    const res = await DELETE(
      new Request("http://localhost/api/v1/invites/not-a-uuid", { method: "DELETE" }),
      { params: Promise.resolve({ id: "not-a-uuid" }) }
    );
    expect(res.status).toBe(400);
    const body = await res.json();
    expect(body.error.code).toBe("INVALID_ID");
  });

  it.each([
    ["Convite não encontrado.", 404, "INVITE_NOT_FOUND"],
    ["Convite expirado.", 410, "INVITE_EXPIRED"],
    ["Convite esgotado.", 409, "INVITE_EXHAUSTED"],
    ["Vínculo já ativo com este coach.", 409, "ALREADY_LINKED"],
    ["Você não pode resgatar seu próprio convite.", 400, "SELF_INVITE"],
  ])("POST /redeem maps SQL error '%s' to %i %s", async (message, status, code) => {
    mockedAuth.mockResolvedValueOnce({
      user: { id: "student-1" },
      supabase: {
        rpc: vi.fn().mockResolvedValue({ data: null, error: { message } }),
      },
    } as never);

    const res = await REDEEM(
      new Request("http://localhost/api/v1/invites/redeem", {
        method: "POST",
        body: JSON.stringify({ code: "abcd2345" }),
      })
    );

    expect(res.status).toBe(status);
    const body = await res.json();
    expect(body.error.code).toBe(code);
  });

  it("POST /redeem returns 200 with link on success", async () => {
    const link = {
      id: "link-1",
      coach_id: "coach-1",
      student_id: "student-1",
      status: "active",
    };

    mockedAuth.mockResolvedValueOnce({
      user: { id: "student-1" },
      supabase: {
        rpc: vi.fn().mockResolvedValue({ data: link, error: null }),
      },
    } as never);

    const res = await REDEEM(
      new Request("http://localhost/api/v1/invites/redeem", {
        method: "POST",
        body: JSON.stringify({ code: "abcd2345" }),
      })
    );

    expect(res.status).toBe(200);
    const body = await res.json();
    expect(body).toEqual({ ok: true, data: { link } });
  });
});
