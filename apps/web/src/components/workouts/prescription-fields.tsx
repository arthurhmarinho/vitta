"use client";

import { useState } from "react";
import type { HydratedWorkout, HydratedWorkoutExercise } from "@/lib/api/workouts";
import { parsePrescription, toPrescriptionDraft, type PrescriptionDraft } from "@/lib/prescription";

/** 16 px no celular: abaixo disso o iOS dá zoom ao focar. */
const INPUT =
  "mt-0.5 w-full rounded border border-[var(--app-border)] bg-[var(--app-bg)] px-2 text-base text-[var(--app-fg)] focus:border-vitta-blue focus:outline-none sm:text-xs";

const FIELDS = [
  ["target_sets", "Séries", "numeric", ""],
  ["target_reps", "Reps", "numeric", ""],
  ["target_load_kg", "Carga (kg)", "decimal", "—"],
  ["target_rpe", "PSE (1–10)", "numeric", "—"],
  ["rest_seconds", "Descanso (s)", "numeric", "90"],
] as const;

type PrescriptionFieldsProps = {
  draft: PrescriptionDraft;
  onChange: (patch: Partial<PrescriptionDraft>) => void;
  autoFocus?: boolean;
};

export function PrescriptionFields({ draft, onChange, autoFocus }: PrescriptionFieldsProps) {
  return (
    <div className="space-y-2">
      <div className="grid grid-cols-2 gap-2 sm:grid-cols-5">
        {FIELDS.map(([field, label, inputMode, placeholder], index) => (
          <label key={field} className="text-[11px] text-[var(--app-fg-muted)]">
            {label}
            <input
              type="text"
              inputMode={inputMode}
              autoFocus={autoFocus && index === 0}
              value={draft[field]}
              onChange={(e) => onChange({ [field]: e.target.value })}
              placeholder={placeholder}
              className={`${INPUT} h-9 font-mono tabular-nums sm:h-8`}
            />
          </label>
        ))}
      </div>
      <label className="block text-[11px] text-[var(--app-fg-muted)]">
        Instruções para o aluno
        <textarea
          rows={2}
          maxLength={300}
          value={draft.notes}
          onChange={(e) => onChange({ notes: e.target.value })}
          placeholder="Ex.: comece com 34 kg de aquecimento antes das séries"
          className={`${INPUT} py-1.5`}
        />
      </label>
    </div>
  );
}

type ExerciseFormProps = {
  workoutId: string;
  item: HydratedWorkoutExercise;
  onDirtyChange: (dirty: boolean) => void;
  onSaved: (item: HydratedWorkoutExercise) => void;
  onReloaded: (workout: HydratedWorkout) => void;
  onCancel: () => void;
};

export function ExerciseForm({ workoutId, item, onDirtyChange, onSaved, onReloaded, onCancel }: ExerciseFormProps) {
  const [draft, setDraft] = useState(() => toPrescriptionDraft(item));
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [stale, setStale] = useState(false);
  const name = item.exercise?.name ?? "Exercício";

  function change(patch: Partial<PrescriptionDraft>) {
    const next = { ...draft, ...patch };
    setDraft(next);
    onDirtyChange(JSON.stringify(next) !== JSON.stringify(toPrescriptionDraft(item)));
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    const parsed = parsePrescription(draft);
    if (!parsed.ok) {
      setError(parsed.error);
      return;
    }
    setError(null);
    setBusy(true);
    try {
      const res = await fetch(`/api/v1/workouts/${workoutId}/exercises/${item.id}`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(parsed.value),
      });
      const json = await res.json();
      if (!res.ok || !json.ok) {
        setStale(res.status === 404);
        setError(json?.error?.message ?? "Não foi possível salvar o exercício.");
        return;
      }
      onSaved({ ...json.data.exercise, exercise: item.exercise });
    } catch {
      setError("Erro de rede ao salvar o exercício.");
    } finally {
      setBusy(false);
    }
  }

  async function handleReload() {
    setBusy(true);
    try {
      const res = await fetch(`/api/v1/workouts/${workoutId}`);
      const json = await res.json();
      if (!res.ok || !json.ok) {
        setError(json?.error?.message ?? "Não foi possível recarregar o treino.");
        return;
      }
      onReloaded(json.data.workout);
    } catch {
      setError("Erro de rede ao recarregar o treino.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <form
      onSubmit={handleSubmit}
      onKeyDown={(e) => {
        if (e.key === "Escape" && !busy) {
          e.preventDefault();
          onCancel();
        }
      }}
      aria-label={`Editar ${name}`}
      className="space-y-3"
    >
      <p className="text-sm font-medium">{name}</p>
      <PrescriptionFields draft={draft} onChange={change} autoFocus />
      {error ? (
        <p role="alert" className="text-xs text-red-600 dark:text-red-400">
          {error}
        </p>
      ) : null}
      <div className="flex flex-wrap justify-end gap-2">
        {stale ? (
          <button
            type="button"
            disabled={busy}
            onClick={handleReload}
            className="mr-auto rounded-md border border-[var(--app-border)] px-3 py-1.5 text-xs font-medium hover:bg-[var(--app-surface-muted)] disabled:opacity-60"
          >
            Recarregar treino
          </button>
        ) : null}
        <button
          type="button"
          disabled={busy}
          onClick={onCancel}
          className="rounded-md border border-[var(--app-border)] px-3 py-1.5 text-xs font-medium text-[var(--app-fg-muted)] hover:bg-[var(--app-surface-muted)] disabled:opacity-60"
        >
          Cancelar
        </button>
        <button
          type="submit"
          disabled={busy}
          className="rounded-md bg-vitta-blue px-3 py-1.5 text-xs font-medium text-white hover:opacity-90 disabled:opacity-60"
        >
          {busy ? "Salvando..." : "Salvar"}
        </button>
      </div>
    </form>
  );
}
