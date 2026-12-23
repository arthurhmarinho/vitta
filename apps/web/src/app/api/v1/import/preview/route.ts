import { getAuthenticatedClient } from "@/lib/api/auth";
import { loadImportCatalog, resolveImportStudent, saoPauloDate } from "@/lib/api/import";
import { fetchAllRows } from "@/lib/api/paginate";
import { apiError, ok, parseJsonBody } from "@/lib/api/response";
import { exerciseKey, matchExercise } from "@/lib/import/match-exercise";
import { parseWorkoutText } from "@/lib/import/parse-workout-text";
import type { ImportPreview, PreviewExercise } from "@/lib/import/types";
import { previewImportSchema } from "@/lib/schemas/import";

const titleKey = (title: string) =>
  title.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().replace(/\s+/g, " ").trim();

export async function POST(request: Request) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const body = await parseJsonBody(request, previewImportSchema);
  if (!body.ok) return body.response;

  const target = await resolveImportStudent(ctx, body.data.student_id);
  if ("response" in target) return target.response;

  const parsed = parseWorkoutText(body.data.text, saoPauloDate(new Date()));
  if (parsed.sessions.length > 200) {
    return apiError(400, "IMPORT_TOO_LARGE", "Divida o texto em partes menores.");
  }

  const [loaded, done] = await Promise.all([
    loadImportCatalog(ctx, target.studentId, target.isCoach),
    fetchAllRows<{ started_at: string }>((from, to) =>
      ctx.supabase
        .from("workout_sessions")
        .select("started_at")
        .eq("student_id", target.studentId)
        .not("completed_at", "is", null)
        .order("started_at", { ascending: true })
        .order("id", { ascending: true })
        .range(from, to)
    ),
  ]);
  if (!loaded || done.error) {
    return apiError(500, "IMPORT_PREVIEW_FAILED", "Não foi possível analisar o texto.");
  }

  const doneDays = new Set(done.data.map((row) => saoPauloDate(new Date(row.started_at))));
  const severalSenders = new Set(parsed.sessions.map((s) => s.sender).filter(Boolean)).size > 1;
  const exercises = new Map<string, PreviewExercise>();

  const sessions = parsed.sessions.map((session) => {
    const sameTitle = loaded.workouts.filter((w) => titleKey(w.title) === titleKey(session.title));
    return {
      id: crypto.randomUUID(),
      date: session.date,
      title: session.title,
      sender: severalSenders ? session.sender : null,
      workout_id: sameTitle.length === 1 ? sameTitle[0].id : null,
      duplicate: doneDays.has(session.date),
      exercises: session.exercises.map(({ raw_name, sets }) => {
        const key = exerciseKey(raw_name);
        if (!exercises.has(key)) {
          exercises.set(key, { ...matchExercise(raw_name, loaded.catalog), raw_name });
        }
        return { key, raw_name, sets };
      }),
    };
  });

  return ok<ImportPreview>({
    import_id: crypto.randomUUID(),
    sessions,
    exercises: Array.from(exercises.values()),
    catalog: loaded.catalog,
    issues: parsed.issues,
  });
}
