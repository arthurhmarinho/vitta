import { describe, expect, it } from "vitest";
import { formatHeaderDate, formatKg, titleKey } from "@/lib/format";

describe("format", () => {
  it("formatKg usa pt-BR com até 2 casas", () => {
    expect([82, 82.5, 81.25].map(formatKg)).toEqual(["82 kg", "82,5 kg", "81,25 kg"]);
  });

  it("formatHeaderDate usa o dia de São Paulo", () => {
    expect(formatHeaderDate(new Date("2026-12-24T01:30:00Z"))).toBe("qua 23.12");
  });

  it("titleKey ignora acento, caixa e espaços", () => {
    expect(titleKey("  Inferiores   Á ")).toBe(titleKey("inferiores a"));
  });
});
