import { describe, expect, it } from "vitest";
import { GET } from "@/app/api/v1/health/route";

describe("GET /api/v1/health", () => {
  it("returns 200 with healthy service payload", async () => {
    const res = await GET();
    expect(res.status).toBe(200);

    const body = await res.json();
    expect(body.ok).toBe(true);
    expect(body.data.service).toBe("vitta-api");
    expect(body.data.version).toBe("0.1.0");
    expect(body.data.status).toBe("healthy");
    expect(typeof body.data.timestamp).toBe("string");
  });
});
