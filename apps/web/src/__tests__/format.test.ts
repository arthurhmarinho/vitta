import { describe, expect, it } from "vitest";
import { formatDay, formatDeltaKg, formatHeaderDate, formatKg, formatPct, titleKey } from "@/lib/format";

describe("format", () => {
  it("formatKg usa pt-BR com até 2 casas", () => {
    expect([82, 82.5, 81.25].map(formatKg)).toEqual(["82 kg", "82,5 kg", "81,25 kg"]);
  });

  it("formatHeaderDate usa o dia de São Paulo", () => {
    expect(formatHeaderDate(new Date("2026-12-24T01:30:00Z"))).toBe("qua 23.12");
  });

  it("variação e percentual usam o sinal de menos", () => {
    expect([-9, 0, 2.5].map(formatDeltaKg)).toEqual(["−9 kg", "0 kg", "+2,5 kg"]);
    expect([12.5, -3, 0, null].map(formatPct)).toEqual(["+12,5%", "−3%", "0%", "—"]);
  });

  it("formatDay usa São Paulo e mostra o ano só quando não é o atual", () => {
    const now = new Date("2026-12-25T12:00:00Z");
    expect(formatDay("2026-12-23T15:00:00Z", now)).toBe("23.12");
    expect(formatDay("2025-12-23T15:00:00Z", now)).toBe("23.12.25");
    expect(formatDay("2026-12-24T00:30:00Z", now)).toBe("23.12");
    expect(formatDay("sem data", now)).toBe("sem data");
  });

  it("titleKey ignora acento, caixa e espaços", () => {
    expect(titleKey("  Inferiores   Á ")).toBe(titleKey("inferiores a"));
  });
});
