import { describe, expect, it } from "vitest";
import { hydrateWorkouts } from "@/lib/api/workouts";

/** Imita o PostgREST: filtra por `in`, ordena pelos `order` pedidos e corta em 1000 linhas. */
function fakeSupabase(items: Record<string, unknown>[], failOnBatch = 0) {
  const batches: number[] = [];
  const supabase = {
    from: (table: string) => {
      const orders: string[] = [];
      let ids: string[] = [];
      const run = (from = 0, to = 999) => {
        if (table !== "workout_exercises") return { data: [], error: null };
        if (from === 0) batches.push(ids.length);
        if (batches.length === failOnBatch) return { data: null, error: { message: "boom" } };
        const rows = items
          .filter((row) => ids.includes(row.workout_id as string))
          .sort((a, b) => {
            for (const key of orders) {
              const [x, y] = [a[key] as string | number, b[key] as string | number];
              if (x !== y) return x < y ? -1 : 1;
            }
            return 0;
          });
        return { data: rows.slice(from, Math.min(to + 1, from + 1000)), error: null };
      };
      const query = {
        select: () => query,
        in: (_column: string, values: string[]) => ((ids = values), query),
        order: (column: string) => (orders.push(column), query),
        range: async (from: number, to: number) => run(from, to),
        then: (resolve: (value: unknown) => unknown) => resolve(run()),
      };
      return query;
    },
  };
  return { supabase: supabase as never, batches };
}

const workouts = Array.from({ length: 150 }, (_, i) => ({ id: `w${i}`, coach_id: "c", student_id: null })) as never[];
const items = Array.from({ length: 150 * 12 }, (_, i) => ({
  id: `e${String(i).padStart(5, "0")}`,
  workout_id: `w${i % 150}`,
  exercise_id: "x",
  sort_order: 11 - Math.floor(i / 150),
}));

describe("hydrateWorkouts", () => {
  it("traz mais de 1000 exercícios, em lotes de 100 treinos e em ordem", async () => {
    const { supabase, batches } = fakeSupabase(items);
    const { data } = await hydrateWorkouts(supabase, workouts);
    expect(batches).toEqual([100, 50]);
    expect(data!.reduce((total, w) => total + w.exercises.length, 0)).toBe(1800);
    for (const w of data!) {
      expect(w.exercises.map((e) => e.sort_order)).toEqual([0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11]);
    }
  });

  it("devolve erro se um lote falhar", async () => {
    const { supabase } = fakeSupabase(items, 2);
    expect(await hydrateWorkouts(supabase, workouts)).toEqual({
      data: null,
      error: "WORKOUT_EXERCISES_FETCH_FAILED",
    });
  });
});
