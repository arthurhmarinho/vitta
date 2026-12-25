import { describe, expect, it } from "vitest";
import { rpeFloor } from "@/components/charts/load-rpe-chart";

describe("load-rpe-chart", () => {
  it("rpeFloor desce o eixo só quando há PSE abaixo de 6", () => {
    expect([8, 6, 5, 4, 1, null].map((rpe) => rpeFloor([rpe, 9]))).toEqual([6, 6, 4, 4, 0, 6]);
    expect(rpeFloor([])).toBe(6);
  });
});
