import { beforeEach, describe, expect, it, vi } from "vitest";
import { POST } from "@/app/api/v1/import/route";
import { DELETE } from "@/app/api/v1/import/[id]/route";
import { POST as PREVIEW } from "@/app/api/v1/import/preview/route";
import { getAuthenticatedClient } from "@/lib/api/auth";
import { buildImportRequest } from "@/lib/import/build-request";
import type { ImportPreview } from "@/lib/import/types";
import { importSchema } from "@/lib/schemas/import";

vi.mock("@/lib/api/auth", () => ({ getAuthenticatedClient: vi.fn() }));
const mockedAuth = vi.mocked(getAuthenticatedClient);

const ME = "11111111-1111-4111-8111-111111111111";
const OTHER = "22222222-2222-4222-8222-222222222222";
const EXERCISE = "33333333-3333-4333-8333-333333333333";
const NEW = "44444444-4444-4444-8444-444444444444";
const SESSION = "55555555-5555-4555-8555-555555555555";
const IMPORT = "66666666-6666-4666-8666-666666666666";

function fakeSupabase(tables: Record<string, unknown[]>) {
  const calls: [string, string, unknown[]][] = [];
  const from = (table: string) => {
    const query: Record<string, unknown> = {};
    for (const method of ["select", "eq", "not", "or", "in", "order", "range", "delete"]) {
      query[method] = (...args: unknown[]) => {
        calls.push([table, method, args]);
        return query;
      };
    }
    query.maybeSingle = async () => ({ data: tables[table]?.[0] ?? null, error: null });
    query.then = (resolve: (value: unknown) => unknown) =>
      Promise.resolve({ data: tables[table] ?? [], error: null }).then(resolve);
    return query;
  };
  const rpc = vi.fn(async () => ({ data: 1, error: null }));
  return { supabase: { from, rpc }, rpc, calls };
}

function login(tables: Record<string, unknown[]>) {
  const fake = fakeSupabase(tables);
  mockedAuth.mockResolvedValueOnce({ user: { id: ME }, supabase: fake.supabase } as never);
  return fake;
}

const student = {
  profiles: [{ role: "student" }],
  exercises: [{ id: EXERCISE, coach_id: null, name: "Supino reto", muscle_group: "Peito" }],
};

const request = (body: unknown) =>
  new Request("http://localhost/api/v1/import", { method: "POST", body: JSON.stringify(body) });

const payload = (overrides: Record<string, unknown> = {}) => ({
  import_id: IMPORT,
  new_exercises: [{ id: NEW, name: "SUPINO de RETO", muscle_group: "Peito" }],
  sessions: [
    {
      id: SESSION,
      date: "2025-11-12",
      title: "Treino A",
      workout_id: null,
      sets: [EXERCISE, NEW].map((exercise_id) => ({ exercise_id, load_kg: 40, reps: 10, rpe: 8, notes: null })),
    },
  ],
  ...overrides,
});

describe("/api/v1/import", () => {
  beforeEach(() => vi.clearAllMocks());

  it("401 sem login", async () => {
    mockedAuth.mockResolvedValueOnce(null);
    expect((await PREVIEW(request({ text: "x" }))).status).toBe(401);
  });

  it("aluno não importa para outra pessoa", async () => {
    login(student);
    expect((await PREVIEW(request({ text: "x", student_id: OTHER }))).status).toBe(403);
  });

  it("coach sem vínculo recebe 403", async () => {
    login({ profiles: [{ role: "coach" }] });
    const res = await POST(request(payload({ student_id: OTHER })));
    expect((await res.json()).error.code).toBe("STUDENT_NOT_LINKED");
  });

  it("prévia reconhece, marca duplicado e não grava", async () => {
    const fake = login({ ...student, workout_sessions: [{ started_at: "2025-11-12T15:00:00Z" }] });
    const res = await PREVIEW(request({ text: "12/11/2025\nSupino reto 3x10 40kg PSE 8" }));
    const { data } = await res.json();
    expect(data.sessions[0].duplicate).toBe(true);
    expect(data.exercises[0].match_id).toBe(EXERCISE);
    expect(fake.rpc).not.toHaveBeenCalled();
  });

  it("reaproveita exercício existente e numera as séries", async () => {
    const fake = login(student);
    expect((await POST(request(payload()))).status).toBe(201);
    const args = (fake.rpc.mock.calls[0] as unknown[])[1] as {
      p_exercises: unknown[];
      p_sessions: { started_at: string; sets: { exercise_id: string; set_number: number }[] }[];
    };
    expect(args.p_exercises).toEqual([]);
    expect(args.p_sessions[0].started_at).toBe("2025-11-12T12:00:00.000Z");
    expect(args.p_sessions[0].sets.map((s) => [s.exercise_id, s.set_number])).toEqual([
      [EXERCISE, 1],
      [EXERCISE, 2],
    ]);
  });

  it("rejeita data futura e data inexistente", async () => {
    for (const date of ["2999-01-01", "2025-02-31"]) {
      const fake = login(student);
      const base = payload();
      const res = await POST(request({ ...base, sessions: [{ ...base.sessions[0], date }] }));
      expect(res.status).toBe(400);
      expect(fake.rpc).not.toHaveBeenCalled();
    }
  });

  it("desfazer só apaga o que a própria pessoa importou", async () => {
    const fake = login({ workout_sessions: [{ id: SESSION }] });
    const res = await DELETE(new Request("http://localhost"), { params: Promise.resolve({ id: IMPORT }) });
    expect((await res.json()).data).toEqual({ deleted: 1 });
    const filters = fake.calls.filter(([, method]) => method === "eq").map(([, , args]) => args);
    expect(filters).toEqual([["import_id", IMPORT], ["imported_by", ME]]);
  });
});

describe("buildImportRequest", () => {
  const set = { load_kg: 40, reps: 10, rpe: 8, notes: null };
  const preview: ImportPreview = {
    import_id: IMPORT,
    catalog: [],
    issues: [],
    exercises: [
      { key: "a", raw_name: "Supino", match_id: EXERCISE, suggestion_ids: [] },
      { key: "b", raw_name: "Invento", match_id: null, suggestion_ids: [] },
    ],
    sessions: [
      {
        id: SESSION, date: "2025-11-12", title: "A", sender: null, workout_id: null, duplicate: false,
        exercises: [
          { key: "a", raw_name: "Supino", sets: [set] },
          { key: "b", raw_name: "Invento", sets: [set] },
        ],
      },
    ],
  };
  const selected = new Set([SESSION]);

  it("aponta o que falta decidir", () => {
    expect(buildImportRequest(preview, selected, {}).missing).toEqual(["Invento"]);
    expect(
      buildImportRequest(preview, selected, { b: { type: "new", id: NEW, name: "Invento", muscle_group: "" } }).missing
    ).toEqual(["Invento"]);
  });

  it("monta o corpo com novo, ignorado e desmarcado", () => {
    const created = buildImportRequest(preview, selected, {
      b: { type: "new", id: NEW, name: " Invento ", muscle_group: "Core" },
    });
    expect(created.body.new_exercises).toEqual([{ id: NEW, name: "Invento", muscle_group: "Core" }]);
    expect(created.body.sessions[0].sets.map((s) => s.exercise_id)).toEqual([EXERCISE, NEW]);

    const ignored = buildImportRequest(preview, selected, { a: { type: "ignore" }, b: { type: "ignore" } });
    expect(ignored.body.sessions).toEqual([]);
    expect(buildImportRequest(preview, new Set(), {}).body.sessions).toEqual([]);
  });
});

describe("importSchema", () => {
  it("aceita campos nulos omitidos, como o app Android envia", () => {
    const parsed = importSchema.parse({
      import_id: IMPORT,
      new_exercises: [],
      sessions: [{ id: SESSION, date: "2025-11-12", title: "A", sets: [{ exercise_id: EXERCISE, load_kg: 1, reps: 1 }] }],
    });
    expect(parsed.sessions[0].workout_id).toBeNull();
    expect(parsed.sessions[0].sets[0].rpe).toBeNull();
  });
});
