import { describe, expect, it } from "vitest";
import { z } from "zod";
import { apiError, created, ok, parseJsonBody } from "@/lib/api/response";

describe("api response helpers", () => {
  it("wraps success payload with ok()", async () => {
    const res = ok({ hello: "vitta" });
    expect(res.status).toBe(200);
    await expect(res.json()).resolves.toEqual({
      ok: true,
      data: { hello: "vitta" },
    });
  });

  it("uses 201 status in created()", async () => {
    const res = created({ id: "123" });
    expect(res.status).toBe(201);
    await expect(res.json()).resolves.toEqual({
      ok: true,
      data: { id: "123" },
    });
  });

  it("formats error payload with and without details", async () => {
    const simple = apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
    expect(simple.status).toBe(401);
    await expect(simple.json()).resolves.toEqual({
      ok: false,
      error: {
        code: "UNAUTHORIZED",
        message: "Autenticação necessária.",
      },
    });

    const withDetails = apiError(400, "VALIDATION_ERROR", "Inválido", { name: ["Obrigatório"] });
    await expect(withDetails.json()).resolves.toEqual({
      ok: false,
      error: {
        code: "VALIDATION_ERROR",
        message: "Inválido",
        details: { name: ["Obrigatório"] },
      },
    });
  });

  it("parses valid JSON body against Zod schema", async () => {
    const schema = z.object({ name: z.string().min(2) });
    const req = new Request("http://localhost/test", {
      method: "POST",
      body: JSON.stringify({ name: "Arthur" }),
    });

    const result = await parseJsonBody(req, schema);
    expect(result.ok).toBe(true);
    if (result.ok) {
      expect(result.data).toEqual({ name: "Arthur" });
    }
  });

  it("returns 400 INVALID_JSON on malformed JSON", async () => {
    const schema = z.object({ name: z.string() });
    const req = new Request("http://localhost/test", {
      method: "POST",
      body: "{bad-json",
    });

    const result = await parseJsonBody(req, schema);
    expect(result.ok).toBe(false);
    if (!result.ok) {
      expect(result.response.status).toBe(400);
      const body = await result.response.json();
      expect(body.error.code).toBe("INVALID_JSON");
    }
  });

  it("returns 400 VALIDATION_ERROR on schema mismatch", async () => {
    const schema = z.object({ name: z.string().min(3) });
    const req = new Request("http://localhost/test", {
      method: "POST",
      body: JSON.stringify({ name: "A" }),
    });

    const result = await parseJsonBody(req, schema);
    expect(result.ok).toBe(false);
    if (!result.ok) {
      expect(result.response.status).toBe(400);
      const body = await result.response.json();
      expect(body.error.code).toBe("VALIDATION_ERROR");
      expect(body.error.details.name).toBeDefined();
    }
  });
});
