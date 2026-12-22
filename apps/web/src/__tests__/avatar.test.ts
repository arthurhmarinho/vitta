import { describe, expect, it } from "vitest";
import { fitWithin } from "@/lib/avatar";

describe("fitWithin", () => {
  it("não amplia imagem pequena", () => {
    expect(fitWithin(300, 200, 512)).toEqual({ width: 300, height: 200 });
  });

  it("limita o lado maior mantendo a proporção", () => {
    expect(fitWithin(4000, 3000, 512)).toEqual({ width: 512, height: 384 });
    expect(fitWithin(3000, 4000, 512)).toEqual({ width: 384, height: 512 });
  });

  it("nunca zera o lado menor", () => {
    expect(fitWithin(20000, 10, 512)).toEqual({ width: 512, height: 1 });
  });
});
