"use client";

import { useId, useRef, useState, type ReactNode } from "react";
import { ChevronDown, Pencil } from "lucide-react";
import { ExerciseForm } from "@/components/workouts/prescription-fields";
import type { HydratedWorkout, HydratedWorkoutExercise } from "@/lib/api/workouts";
import { formatKg } from "@/lib/format";

type WorkoutBlockProps = {
  workout: HydratedWorkout;
  defaultOpen?: boolean;
  actions?: ReactNode;
  /** Presente: cada exercício vira um botão de edição. Ausente: só leitura. */
  onExerciseSaved?: (item: HydratedWorkoutExercise) => void;
  onReloaded?: (workout: HydratedWorkout) => void;
};

function summary(item: HydratedWorkoutExercise): string {
  return [
    `${item.target_sets} × ${item.target_reps}`,
    item.target_load_kg !== null ? formatKg(item.target_load_kg) : null,
    item.target_rpe !== null ? `PSE ${item.target_rpe}` : null,
    item.rest_seconds !== null ? `${item.rest_seconds} s` : null,
  ]
    .filter(Boolean)
    .join(" · ");
}

export function WorkoutBlock({ workout, defaultOpen = false, actions, onExerciseSaved, onReloaded }: WorkoutBlockProps) {
  const id = useId();
  const [open, setOpen] = useState(defaultOpen);
  const [editingId, setEditingId] = useState<string | null>(null);
  const dirty = useRef(false);
  const focusId = useRef<string | null>(null);
  const count = workout.exercises.length;

  function canLeave() {
    if (dirty.current && !window.confirm("Descartar as alterações deste exercício?")) return false;
    dirty.current = false;
    return true;
  }

  function toggle() {
    if (open && !canLeave()) return;
    if (open) setEditingId(null);
    setOpen(!open);
  }

  function edit(itemId: string) {
    if (canLeave()) setEditingId(itemId);
  }

  function close(itemId: string) {
    // Um salvamento atrasado não pode fechar o exercício aberto depois dele.
    setEditingId((current) => {
      if (current !== itemId) return current;
      dirty.current = false;
      focusId.current = itemId;
      return null;
    });
  }

  return (
    <section className="rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)]">
      <div className="flex flex-wrap items-center gap-x-3 px-4 py-3">
        <h3 className="min-w-0 flex-1 basis-60">
          <button
            type="button"
            aria-expanded={open}
            aria-controls={id}
            onClick={toggle}
            className="flex w-full items-center gap-2 rounded-md text-left focus-visible:outline-2 focus-visible:outline-vitta-blue"
          >
            <ChevronDown
              aria-hidden="true"
              className={`h-4 w-4 shrink-0 text-[var(--app-fg-muted)] transition-transform ${open ? "" : "-rotate-90"}`}
            />
            <span className="min-w-0">
              <span className="flex flex-wrap items-center gap-2">
                <span className="text-base font-semibold tracking-[-0.01em]">{workout.title}</span>
                {!workout.is_active ? (
                  <span className="rounded bg-amber-500/10 px-1.5 py-0.5 text-[11px] font-normal text-amber-700 dark:text-amber-400">
                    Inativo
                  </span>
                ) : null}
              </span>
              <span className="block font-mono text-xs font-normal text-[var(--app-fg-muted)] tabular-nums">
                {count} {count === 1 ? "exercício" : "exercícios"}
                {workout.estimated_minutes ? ` · ~${workout.estimated_minutes} min` : ""}
              </span>
            </span>
          </button>
        </h3>
        {actions ? <div className="flex flex-wrap items-center gap-1.5 pt-2 sm:pt-0">{actions}</div> : null}
      </div>

      {open ? (
        <div id={id} className="border-t border-[var(--app-border)]">
          {workout.coach_note ? (
            <blockquote className="mx-4 mt-3 border-l-2 border-vitta-blue pl-3 text-xs leading-relaxed whitespace-pre-line text-[var(--app-fg-muted)]">
              {workout.coach ? (
                <span className="font-medium text-[var(--app-fg)]">{workout.coach.full_name}: </span>
              ) : null}
              {workout.coach_note}
            </blockquote>
          ) : null}

          <ol className="divide-y divide-[var(--app-border)]">
            {workout.exercises.map((item, index) => {
              const name = item.exercise?.name ?? "Exercício";
              const detailsId = `${id}-${item.id}`;
              const content = (
                <>
                  <span aria-hidden="true" className="w-5 shrink-0 font-mono text-xs text-[var(--app-fg-muted)] tabular-nums">
                    {index + 1}.
                  </span>
                  <span id={detailsId} className="block min-w-0 flex-1">
                    <span className="block text-sm font-medium text-[var(--app-fg)]">{name}</span>
                    <span className="block text-xs text-[var(--app-fg-muted)]">{item.exercise?.muscle_group}</span>
                    <span className="mt-1 block font-mono text-xs tabular-nums">{summary(item)}</span>
                    {item.notes ? (
                      <span className="mt-1.5 block text-xs break-words whitespace-pre-line">
                        <span className="block font-medium text-[var(--app-fg-muted)]">Instruções do coach</span>
                        {item.notes}
                      </span>
                    ) : null}
                  </span>
                </>
              );

              return (
                <li key={item.id}>
                  {!onExerciseSaved ? (
                    <div className="flex gap-2 px-4 py-3">{content}</div>
                  ) : editingId === item.id ? (
                    <div className="bg-[var(--app-surface-muted)]/40 px-4 py-3">
                      <ExerciseForm
                        workoutId={workout.id}
                        item={item}
                        onDirtyChange={(value) => (dirty.current = value)}
                        onSaved={(saved) => {
                          onExerciseSaved(saved);
                          close(item.id);
                        }}
                        onReloaded={(fresh) => {
                          dirty.current = false;
                          setEditingId(null);
                          onReloaded?.(fresh);
                        }}
                        onCancel={() => close(item.id)}
                      />
                    </div>
                  ) : (
                    <button
                      type="button"
                      aria-label={`Editar ${name}`}
                      aria-describedby={detailsId}
                      onClick={() => edit(item.id)}
                      ref={(node) => {
                        if (node && focusId.current === item.id) {
                          focusId.current = null;
                          node.focus();
                        }
                      }}
                      className="flex w-full gap-2 px-4 py-3 text-left transition-colors hover:bg-[var(--app-surface-muted)]/60 focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-vitta-blue"
                    >
                      {content}
                      <Pencil aria-hidden="true" className="h-3.5 w-3.5 shrink-0 text-[var(--app-fg-muted)] opacity-60" />
                    </button>
                  )}
                </li>
              );
            })}
          </ol>
        </div>
      ) : null}
    </section>
  );
}
