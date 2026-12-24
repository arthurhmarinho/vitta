import { describe, expect, it } from "vitest";
import { parsePrescription, toPrescriptionDraft, type PrescriptionDraft } from "@/lib/prescription";

const DRAFT: PrescriptionDraft = {
  target_sets: "4",
  target_reps: "8",
  target_load_kg: "",
  target_rpe: "",
  rest_seconds: "",
  notes: "",
};

const parse = (patch: Partial<PrescriptionDraft>) => parsePrescription({ ...DRAFT, ...patch });

describe("parsePrescription", () => {
  it.each(["81,25", "81.25", " 81,25 "])("carga %s", (load) => {
    expect(parse({ target_load_kg: load })).toMatchObject({ ok: true, value: { target_load_kg: 81.25 } });
  });

  it("opcional vazio vira null", () => {
    expect(parse({})).toEqual({
      ok: true,
      value: { target_sets: 4, target_reps: 8, target_load_kg: null, target_rpe: null, rest_seconds: null, notes: null },
    });
  });

  it.each(["1,2,3", "abc", "1e3", "0x10"])("%s é erro, não null", (text) => {
    expect(parse({ target_load_kg: text })).toEqual({ ok: false, error: "Carga: informe um número válido." });
  });

  it("séries ou reps vazias", () => {
    const error = { ok: false, error: "Informe séries e repetições." };
    expect(parse({ target_sets: " " })).toEqual(error);
    expect(parse({ target_reps: "" })).toEqual(error);
  });

  it("limites vêm do schema", () => {
    expect(parse({ target_rpe: "11" })).toEqual({ ok: false, error: "PSE máximo é 10." });
    expect(parse({ target_load_kg: "1001" })).toEqual({ ok: false, error: "Carga máxima de 1000 kg." });
  });

  it("ida e volta de uma linha do banco", () => {
    const row = {
      target_sets: 4,
      target_reps: 8,
      target_load_kg: 81.25,
      target_rpe: null,
      rest_seconds: 90,
      notes: "aquecer",
    };
    const draft = toPrescriptionDraft(row as never);
    expect(draft.target_load_kg).toBe("81,25");
    expect(draft.target_rpe).toBe("");
    expect(parsePrescription(draft)).toEqual({ ok: true, value: row });
  });
});
