"use client";

import Link from "next/link";
import { useState } from "react";
import { useRouter } from "next/navigation";
import { BookmarkPlus, CopyPlus, Pencil, Trash2 } from "lucide-react";
import { WorkoutBlock } from "@/components/workouts/workout-block";
import type { HydratedWorkout } from "@/lib/api/workouts";

type CoachWorkoutBlocksProps = {
  workouts: HydratedWorkout[];
  /** Treinos de aluno arquivado: o RLS não deixa alterar. */
  archived?: boolean;
  openId?: string | null;
  notice?: { id: string; text: string } | null;
  /** Escondidos continuam montados, para a busca não descartar o que está sendo digitado. */
  isHidden?: (id: string) => boolean;
  onSend?: (workout: HydratedWorkout) => void;
  onChange: (workout: HydratedWorkout) => void;
  onCreated: (workout: HydratedWorkout) => void;
  onRemoved: (id: string) => void;
};

const ACTION =
  "inline-flex h-7 items-center gap-1 rounded-md border border-[var(--app-border)] px-2 text-xs font-medium text-[var(--app-fg)] transition-colors hover:bg-[var(--app-surface-muted)] disabled:opacity-50";
const SUCCESS =
  "rounded-lg border border-emerald-500/20 bg-emerald-500/10 px-3 py-2 text-xs text-emerald-700 dark:text-emerald-400";

export function CoachWorkoutBlocks({
  workouts,
  archived = false,
  openId,
  notice,
  isHidden,
  onSend,
  onChange,
  onCreated,
  onRemoved,
}: CoachWorkoutBlocksProps) {
  const router = useRouter();
  const [busyId, setBusyId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<string | null>(null);

  // refresh() descarta o cache do roteador: voltar no navegador não mostra valores antigos.
  function changed(workout: HydratedWorkout) {
    onChange(workout);
    router.refresh();
  }

  async function request(id: string, url: string, init: RequestInit, fallback: string) {
    setError(null);
    setFeedback(null);
    setBusyId(id);
    try {
      const res = await fetch(url, init);
      const json = await res.json();
      if (!res.ok || !json.ok) {
        setError(json?.error?.message ?? fallback);
        return null;
      }
      return json.data;
    } catch {
      setError(`Erro de rede. ${fallback}`);
      return null;
    } finally {
      setBusyId(null);
    }
  }

  async function handleDelete(workout: HydratedWorkout) {
    const message = workout.student_id
      ? `Excluir "${workout.title}"? O aluno deixa de ver este treino. As sessões já feitas continuam no progresso.`
      : `Excluir "${workout.title}" da biblioteca? As cópias já enviadas continuam com os alunos.`;
    if (!window.confirm(message)) return;
    const data = await request(
      workout.id,
      `/api/v1/workouts/${workout.id}`,
      { method: "DELETE" },
      "Não foi possível excluir o treino."
    );
    if (data) {
      onRemoved(workout.id);
      router.refresh();
    }
  }

  async function handleSaveToLibrary(workout: HydratedWorkout) {
    const data = await request(
      workout.id,
      "/api/v1/workouts",
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          student_id: null,
          title: workout.title,
          coach_note: workout.coach_note,
          estimated_minutes: workout.estimated_minutes,
          exercises: workout.exercises.map((item) => ({
            exercise_id: item.exercise_id,
            target_sets: item.target_sets,
            target_reps: item.target_reps,
            target_load_kg: item.target_load_kg,
            target_rpe: item.target_rpe,
            rest_seconds: item.rest_seconds,
            notes: item.notes,
          })),
        }),
      },
      "Não foi possível salvar na biblioteca."
    );
    if (data) {
      setFeedback(`"${workout.title}" foi salvo na biblioteca.`);
      onCreated(data.workout);
      router.refresh();
    }
  }

  return (
    <div className="space-y-3">
      {error ? (
        <p role="alert" className="rounded-lg border border-red-500/20 bg-red-500/10 px-3 py-2 text-xs text-red-600 dark:text-red-400">
          {error}
        </p>
      ) : null}
      {feedback ? (
        <p role="status" className={SUCCESS}>
          {feedback}
        </p>
      ) : null}

      {workouts.map((workout) => (
        <div key={workout.id} id={`treino-${workout.id}`} hidden={isHidden?.(workout.id)} className="scroll-mt-28 space-y-2 sm:scroll-mt-20">
          {notice?.id === workout.id ? (
            <p role="status" className={SUCCESS}>
              {notice.text}
            </p>
          ) : null}
          <WorkoutBlock
            workout={workout}
            defaultOpen={workout.id === openId}
            onExerciseSaved={
              archived
                ? undefined
                : (saved) =>
                    changed({
                      ...workout,
                      exercises: workout.exercises.map((item) => (item.id === saved.id ? saved : item)),
                    })
            }
            onReloaded={changed}
            actions={
              <>
                {onSend && !workout.student_id ? (
                  <button type="button" onClick={() => onSend(workout)} className={ACTION}>
                    <CopyPlus className="h-3 w-3" />
                    Enviar para aluno
                  </button>
                ) : null}
                {workout.student_id ? (
                  <button
                    type="button"
                    disabled={busyId === workout.id}
                    onClick={() => handleSaveToLibrary(workout)}
                    className={ACTION}
                  >
                    <BookmarkPlus className="h-3 w-3" />
                    Salvar na biblioteca
                  </button>
                ) : null}
                {!archived ? (
                  <Link href={`/app/treinos/${workout.id}`} className={ACTION} aria-label={`Editar treino ${workout.title}`}>
                    <Pencil className="h-3 w-3" />
                    Editar treino
                  </Link>
                ) : null}
                <button
                  type="button"
                  disabled={busyId === workout.id}
                  onClick={() => handleDelete(workout)}
                  className="ml-auto rounded-md p-1.5 text-[var(--app-fg-muted)] transition-colors hover:bg-red-500/10 hover:text-red-600 disabled:opacity-50"
                  aria-label={`Excluir ${workout.title}`}
                >
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              </>
            }
          />
        </div>
      ))}
    </div>
  );
}
