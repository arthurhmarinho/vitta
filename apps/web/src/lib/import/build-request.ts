import type { ImportPreview } from "@/lib/import/types";
import type { ImportInput } from "@/lib/schemas/import";

export type ExerciseDecision =
  | { type: "existing"; exercise_id: string }
  | { type: "new"; id: string; name: string; muscle_group: string }
  | { type: "ignore" };

/** Escolhas + prévia → corpo do POST. `missing` lista o que ainda falta decidir nos treinos marcados. */
export function buildImportRequest(
  preview: ImportPreview,
  selected: ReadonlySet<string>,
  decisions: Record<string, ExerciseDecision>,
  studentId?: string
) {
  const matches = new Map(preview.exercises.map((item) => [item.key, item.match_id]));
  const missing = new Set<string>();
  const created = new Map<string, ImportInput["new_exercises"][number]>();
  const sessions: ImportInput["sessions"] = [];

  for (const session of preview.sessions) {
    if (!selected.has(session.id)) continue;
    const sets: ImportInput["sessions"][number]["sets"] = [];
    for (const exercise of session.exercises) {
      const match = matches.get(exercise.key);
      const decision: ExerciseDecision | undefined =
        decisions[exercise.key] ?? (match ? { type: "existing", exercise_id: match } : undefined);
      if (!decision || (decision.type === "new" && (decision.name.trim().length < 2 || !decision.muscle_group))) {
        missing.add(exercise.raw_name);
        continue;
      }
      if (decision.type === "ignore") continue;
      let exerciseId: string;
      if (decision.type === "new") {
        exerciseId = decision.id;
        created.set(decision.id, {
          id: decision.id,
          name: decision.name.trim(),
          muscle_group: decision.muscle_group as ImportInput["new_exercises"][number]["muscle_group"],
        });
      } else {
        exerciseId = decision.exercise_id;
      }
      sets.push(...exercise.sets.map((set) => ({ exercise_id: exerciseId, ...set })));
    }
    if (sets.length > 0) {
      const { id, date, title, workout_id } = session;
      sessions.push({ id, date, title, workout_id, sets });
    }
  }

  const body: ImportInput = {
    import_id: preview.import_id,
    ...(studentId ? { student_id: studentId } : {}),
    new_exercises: Array.from(created.values()),
    sessions,
  };
  return { body, missing: Array.from(missing) };
}
