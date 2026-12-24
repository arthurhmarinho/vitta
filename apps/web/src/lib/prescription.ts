import { updateWorkoutExerciseSchema } from "@/lib/schemas/workouts";
import type { WorkoutExerciseRow } from "@/lib/supabase/types";

export type PrescriptionDraft = {
  target_sets: string;
  target_reps: string;
  target_load_kg: string;
  target_rpe: string;
  rest_seconds: string;
  notes: string;
};

type Value = ReturnType<typeof updateWorkoutExerciseSchema.parse>;

export function toPrescriptionDraft(item: WorkoutExerciseRow): PrescriptionDraft {
  return {
    target_sets: String(item.target_sets),
    target_reps: String(item.target_reps),
    target_load_kg: item.target_load_kg?.toString().replace(".", ",") ?? "",
    target_rpe: item.target_rpe?.toString() ?? "",
    rest_seconds: item.rest_seconds?.toString() ?? "",
    notes: item.notes ?? "",
  };
}

/** Vazio vira null; o que não é número vira NaN, que o schema recusa (nunca some calado). */
function toNumber(raw: string): number | null {
  const text = raw.trim().replace(",", ".");
  if (!text) return null;
  return /^-?(\d+\.?\d*|\.\d+)$/.test(text) ? Number(text) : NaN;
}

const LABELS: Record<string, string> = {
  target_sets: "Séries",
  target_reps: "Repetições",
  target_load_kg: "Carga",
  target_rpe: "PSE",
  rest_seconds: "Descanso",
};

export function parsePrescription(
  draft: PrescriptionDraft
): { ok: true; value: Value } | { ok: false; error: string } {
  if (!draft.target_sets.trim() || !draft.target_reps.trim()) {
    return { ok: false, error: "Informe séries e repetições." };
  }

  const parsed = updateWorkoutExerciseSchema.safeParse({
    target_sets: toNumber(draft.target_sets),
    target_reps: toNumber(draft.target_reps),
    target_load_kg: toNumber(draft.target_load_kg),
    target_rpe: toNumber(draft.target_rpe),
    rest_seconds: toNumber(draft.rest_seconds),
    notes: draft.notes.trim() || null,
  });
  if (parsed.success) return { ok: true, value: parsed.data };

  const issue = parsed.error.issues[0];
  // NaN é erro de tipo, e a mensagem padrão do Zod é em inglês.
  return {
    ok: false,
    error:
      issue.code === "invalid_type"
        ? `${LABELS[String(issue.path[0])]}: informe um número válido.`
        : issue.message,
  };
}
