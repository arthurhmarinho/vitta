import { getAuthenticatedClient } from "@/lib/api/auth";
import { loadImportCatalog, resolveImportStudent } from "@/lib/api/import";
import { apiError, created, parseJsonBody } from "@/lib/api/response";
import { saoPauloDate } from "@/lib/format";
import { exerciseKey } from "@/lib/import/match-exercise";
import { importSchema } from "@/lib/schemas/import";

export async function POST(request: Request) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const body = await parseJsonBody(request, importSchema);
  if (!body.ok) return body.response;
  const { import_id, new_exercises, sessions } = body.data;

  const target = await resolveImportStudent(ctx, body.data.student_id);
  if ("response" in target) return target.response;

  const now = new Date();
  if (sessions.some((session) => session.date > saoPauloDate(now))) {
    return apiError(400, "FUTURE_DATE", "Há um treino com data no futuro.");
  }

  const loaded = await loadImportCatalog(ctx, target.studentId, target.isCoach);
  if (!loaded) {
    return apiError(500, "IMPORT_FAILED", "Não foi possível importar os treinos.");
  }

  // Exercício "novo" que já existe (ou repetido no pedido) usa o existente.
  const byKey = new Map<string, string>();
  for (const item of loaded.catalog) {
    const key = exerciseKey(item.name);
    if (!byKey.has(key)) byKey.set(key, item.id);
  }
  const replaced = new Map<string, string>();
  const toCreate = new_exercises.filter((item) => {
    const key = exerciseKey(item.name) || item.name.toLowerCase();
    const existing = byKey.get(key);
    // Repetir o mesmo envio encontra o próprio id: a RPC ignora.
    if (existing && existing !== item.id) {
      replaced.set(item.id, existing);
      return false;
    }
    byKey.set(key, item.id);
    return true;
  });

  const payload = [];
  for (const session of sessions) {
    const counts = new Map<string, number>();
    const sets = session.sets.map((set) => {
      const exercise_id = replaced.get(set.exercise_id) ?? set.exercise_id;
      const set_number = (counts.get(exercise_id) ?? 0) + 1;
      counts.set(exercise_id, set_number);
      return { ...set, exercise_id, set_number };
    });
    if (sets.some((set) => set.set_number > 50)) {
      return apiError(400, "VALIDATION_ERROR", "Máximo de 50 séries por exercício.");
    }
    // Meio-dia UTC cai no mesmo dia na web e no Brasil.
    const noon = new Date(`${session.date}T12:00:00Z`);
    payload.push({
      id: session.id,
      title: session.title,
      workout_id: session.workout_id,
      started_at: (noon > now ? now : noon).toISOString(),
      sets,
    });
  }

  const { data: imported, error } = await ctx.supabase.rpc("import_workout_history", {
    p_student_id: target.studentId,
    p_import_id: import_id,
    p_exercises: toCreate,
    p_sessions: payload,
  });

  if (error) {
    if (error.code === "42501") return apiError(403, "FORBIDDEN", "Sem permissão para importar.");
    if (error.code === "23503") return apiError(400, "INVALID_EXERCISE", "Há um exercício inválido.");
    if (error.code === "23505") return apiError(409, "IMPORT_CONFLICT", "Analise o texto de novo.");
    if (error.code === "23514") return apiError(400, "VALIDATION_ERROR", "Há um valor fora do limite.");
    return apiError(500, "IMPORT_FAILED", "Não foi possível importar os treinos.");
  }

  return created({ import_id, imported: imported ?? 0 });
}
