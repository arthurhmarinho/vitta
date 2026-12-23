import { describe, expect, it } from "vitest";
import { fetchSessionSets } from "@/lib/api/paginate";

describe("fetchSessionSets", () => {
  it("traz mais de 1000 séries, em blocos de 100 sessões", async () => {
    const sessionIds = Array.from({ length: 150 }, (_, i) => `s${i}`);
    const rows = sessionIds.flatMap((session_id) =>
      Array.from({ length: 15 }, (_, i) => ({ session_id, set_number: i + 1 }))
    );
    const asked: number[] = [];
    const supabase = {
      from: () => {
        let ids: string[] = [];
        const query = {
          select: () => query,
          order: () => query,
          in: (_column: string, value: string[]) => {
            ids = value;
            asked.push(value.length);
            return query;
          },
          // Como o Supabase: nunca mais de 1000 linhas por resposta.
          range: async (from: number, to: number) => ({
            data: rows.filter((r) => ids.includes(r.session_id)).slice(from, Math.min(to + 1, from + 1000)),
            error: null,
          }),
        };
        return query;
      },
    };

    const { data } = await fetchSessionSets(supabase as never, sessionIds);
    expect(data).toHaveLength(2250);
    expect(asked).toEqual([100, 100, 50]);
  });
});
