import type { SupabaseClient } from "@supabase/supabase-js";
import type { Database, SessionSetRow } from "@/lib/supabase/types";

/** O Supabase corta cada resposta em 1000 linhas. */
const PAGE_SIZE = 1000;
const IDS_PER_QUERY = 100;

export async function fetchAllRows<T>(
  page: (from: number, to: number) => PromiseLike<{ data: T[] | null; error: unknown }>
): Promise<{ data: T[]; error: unknown }> {
  const rows: T[] = [];
  for (let from = 0; ; from += PAGE_SIZE) {
    const { data, error } = await page(from, from + PAGE_SIZE - 1);
    if (error) return { data: [], error };
    rows.push(...(data ?? []));
    if ((data?.length ?? 0) < PAGE_SIZE) return { data: rows, error: null };
  }
}

/** Uma consulta por lote de ids, para a URL não estourar. */
export async function inBatches<T>(
  ids: string[],
  query: (batch: string[]) => PromiseLike<{ data: T[] | null; error: unknown }>
): Promise<{ data: T[]; error: unknown }> {
  const rows: T[] = [];
  for (let start = 0; start < ids.length; start += IDS_PER_QUERY) {
    const { data, error } = await query(ids.slice(start, start + IDS_PER_QUERY));
    if (error) return { data: [], error };
    rows.push(...(data ?? []));
  }
  return { data: rows, error: null };
}

export function fetchSessionSets(
  supabase: SupabaseClient<Database>,
  sessionIds: string[],
  exerciseId?: string
): Promise<{ data: SessionSetRow[]; error: unknown }> {
  return inBatches(sessionIds, (ids) =>
    fetchAllRows<SessionSetRow>((from, to) => {
      let query = supabase
        .from("session_sets")
        .select(
          "id, session_id, exercise_id, set_number, load_kg, reps, rpe, notes, performed_at, created_at, updated_at"
        )
        .in("session_id", ids)
        .order("session_id", { ascending: true })
        .order("set_number", { ascending: true })
        .order("id", { ascending: true });
      if (exerciseId) query = query.eq("exercise_id", exerciseId);
      return query.range(from, to);
    })
  );
}
