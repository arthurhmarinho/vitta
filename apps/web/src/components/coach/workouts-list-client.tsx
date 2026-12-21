"use client";

import Link from "next/link";
import { useState } from "react";
import { CopyPlus, Pencil, Plus, Trash2, X } from "lucide-react";
import type { HydratedWorkout } from "@/lib/api/workouts";

export type StudentOption = {
  id: string;
  full_name: string;
  handle: string | null;
};

type WorkoutsListClientProps = {
  initialWorkouts: HydratedWorkout[];
  students: StudentOption[];
};

type FilterTab = "all" | "assigned" | "templates";

export function WorkoutsListClient({
  initialWorkouts,
  students,
}: WorkoutsListClientProps) {
  const [workouts, setWorkouts] = useState<HydratedWorkout[]>(initialWorkouts);
  const [tab, setTab] = useState<FilterTab>("all");
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const [assignSource, setAssignSource] = useState<HydratedWorkout | null>(null);
  const [assignStudentId, setAssignStudentId] = useState<string>(
    students[0]?.id ?? ""
  );
  const [assigning, setAssigning] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<string | null>(null);

  const visibleWorkouts = workouts.filter((w) => {
    if (tab === "assigned") return w.student_id !== null;
    if (tab === "templates") return w.student_id === null;
    return true;
  });

  const assignedCount = workouts.filter((w) => w.student_id !== null).length;
  const templatesCount = workouts.length - assignedCount;

  async function handleDelete(workout: HydratedWorkout) {
    setError(null);
    setFeedback(null);
    setDeletingId(workout.id);

    try {
      const res = await fetch(`/api/v1/workouts/${workout.id}`, {
        method: "DELETE",
      });
      const json = await res.json();
      if (!res.ok || !json.ok) {
        setError(json?.error?.message ?? "Não foi possível excluir o treino.");
        return;
      }
      setWorkouts((prev) => prev.filter((item) => item.id !== workout.id));
    } catch {
      setError("Erro de rede ao excluir treino.");
    } finally {
      setDeletingId(null);
    }
  }

  async function handleAssign(e: React.FormEvent) {
    e.preventDefault();
    if (!assignSource || !assignStudentId) return;
    setError(null);
    setFeedback(null);
    setAssigning(true);

    try {
      const res = await fetch(`/api/v1/workouts/${assignSource.id}/assign`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ student_id: assignStudentId }),
      });
      const json = await res.json();
      if (!res.ok || !json.ok) {
        setError(json?.error?.message ?? "Não foi possível atribuir o template.");
        return;
      }
      const createdWorkout: HydratedWorkout = json.data.workout;
      setWorkouts((prev) => [createdWorkout, ...prev]);
      setFeedback(`Treino atribuído a ${createdWorkout.student?.full_name ?? "aluno"}.`);
      setAssignSource(null);
    } catch {
      setError("Erro de rede ao atribuir treino.");
    } finally {
      setAssigning(false);
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold leading-[1.25] tracking-[-0.015em]">
            Treinos
          </h1>
          <p className="mt-0.5 text-xs text-[var(--app-fg-muted)]">
            Gerencie templates reutilizáveis e treinos atribuídos aos alunos.
          </p>
        </div>

        <Link
          href="/app/treinos/novo"
          className="inline-flex h-8 items-center gap-1.5 rounded-md bg-vitta-blue px-3 text-xs font-medium text-white transition-opacity hover:opacity-90"
        >
          <Plus className="h-3.5 w-3.5" />
          Novo treino
        </Link>
      </div>

      {error ? (
        <p className="rounded-lg border border-red-500/20 bg-red-500/10 px-3 py-2 text-xs text-red-600 dark:text-red-400">
          {error}
        </p>
      ) : null}
      {feedback ? (
        <p className="rounded-lg border border-emerald-500/20 bg-emerald-500/10 px-3 py-2 text-xs text-emerald-700 dark:text-emerald-400">
          {feedback}
        </p>
      ) : null}

      <section className="rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)]">
        <div className="border-b border-[var(--app-border)] px-4 py-2.5">
          <div className="inline-flex items-center gap-1 rounded-md bg-[var(--app-surface-muted)] p-0.5 text-xs">
            <button
              type="button"
              onClick={() => setTab("all")}
              className={`rounded px-2.5 py-1 font-medium transition-colors ${
                tab === "all"
                  ? "bg-[var(--app-surface)] text-[var(--app-fg)] shadow-sm"
                  : "text-[var(--app-fg-muted)] hover:text-[var(--app-fg)]"
              }`}
            >
              Todos ({workouts.length})
            </button>
            <button
              type="button"
              onClick={() => setTab("assigned")}
              className={`rounded px-2.5 py-1 font-medium transition-colors ${
                tab === "assigned"
                  ? "bg-[var(--app-surface)] text-[var(--app-fg)] shadow-sm"
                  : "text-[var(--app-fg-muted)] hover:text-[var(--app-fg)]"
              }`}
            >
              Atribuídos ({assignedCount})
            </button>
            <button
              type="button"
              onClick={() => setTab("templates")}
              className={`rounded px-2.5 py-1 font-medium transition-colors ${
                tab === "templates"
                  ? "bg-[var(--app-surface)] text-[var(--app-fg)] shadow-sm"
                  : "text-[var(--app-fg-muted)] hover:text-[var(--app-fg)]"
              }`}
            >
              Templates ({templatesCount})
            </button>
          </div>
        </div>

        {visibleWorkouts.length === 0 ? (
          <div className="px-6 py-12 text-center">
            <p className="text-sm font-medium text-[var(--app-fg)]">
              Nenhum treino nesta lista
            </p>
            <p className="mt-1 text-xs text-[var(--app-fg-muted)]">
              Crie um treino ou template para começar a prescrição.
            </p>
            <Link
              href="/app/treinos/novo"
              className="mt-4 inline-flex h-8 items-center gap-1.5 rounded-md bg-vitta-blue px-3 text-xs font-medium text-white hover:opacity-90"
            >
              <Plus className="h-3.5 w-3.5" />
              Criar treino
            </Link>
          </div>
        ) : (
          <ul className="divide-y divide-[var(--app-border)]">
            {visibleWorkouts.map((workout) => {
              const isTemplate = workout.student_id === null;
              return (
                <li
                  key={workout.id}
                  className="flex flex-wrap items-center justify-between gap-3 px-4 py-3.5 hover:bg-[var(--app-surface-muted)]/40"
                >
                  <div className="min-w-0">
                    <div className="flex items-center gap-2">
                      <Link
                        href={`/app/treinos/${workout.id}`}
                        className="truncate text-sm font-medium text-[var(--app-fg)] hover:underline"
                      >
                        {workout.title}
                      </Link>
                      {isTemplate ? (
                        <span className="shrink-0 rounded bg-[var(--app-surface-muted)] px-1.5 py-0.5 text-[11px] text-[var(--app-fg-muted)]">
                          Template
                        </span>
                      ) : (
                        <span className="shrink-0 rounded bg-vitta-blue/10 px-1.5 py-0.5 text-[11px] font-medium text-vitta-blue">
                          {workout.student?.full_name ?? "Aluno"}
                        </span>
                      )}
                      {!workout.is_active ? (
                        <span className="shrink-0 rounded bg-amber-500/10 px-1.5 py-0.5 text-[11px] text-amber-700 dark:text-amber-400">
                          Inativo
                        </span>
                      ) : null}
                    </div>
                    <p className="mt-0.5 font-mono text-xs text-[var(--app-fg-muted)] tabular-nums">
                      {workout.exercises.length}{" "}
                      {workout.exercises.length === 1 ? "exercício" : "exercícios"}
                      {workout.estimated_minutes
                        ? ` · ~${workout.estimated_minutes} min`
                        : ""}
                    </p>
                  </div>

                  <div className="flex shrink-0 items-center gap-1.5">
                    {isTemplate && students.length > 0 ? (
                      <button
                        type="button"
                        onClick={() => {
                          setError(null);
                          setAssignSource(workout);
                          setAssignStudentId(students[0].id);
                        }}
                        className="inline-flex h-7 items-center gap-1 rounded-md border border-[var(--app-border)] px-2 text-xs font-medium text-[var(--app-fg)] transition-colors hover:bg-[var(--app-surface-muted)]"
                      >
                        <CopyPlus className="h-3 w-3" />
                        Atribuir a aluno
                      </button>
                    ) : null}

                    <Link
                      href={`/app/treinos/${workout.id}`}
                      className="rounded-md p-1.5 text-[var(--app-fg-muted)] transition-colors hover:bg-[var(--app-surface-muted)] hover:text-[var(--app-fg)]"
                      aria-label={`Editar ${workout.title}`}
                    >
                      <Pencil className="h-3.5 w-3.5" />
                    </Link>

                    <button
                      type="button"
                      disabled={deletingId === workout.id}
                      onClick={() => handleDelete(workout)}
                      className="rounded-md p-1.5 text-[var(--app-fg-muted)] transition-colors hover:bg-red-500/10 hover:text-red-600 disabled:opacity-50"
                      aria-label={`Excluir ${workout.title}`}
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  </div>
                </li>
              );
            })}
          </ul>
        )}
      </section>

      {assignSource ? (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4 backdrop-blur-[1px]"
          role="dialog"
          aria-modal="true"
          aria-label="Atribuir template a aluno"
          onClick={() => setAssignSource(null)}
        >
          <form
            onSubmit={handleAssign}
            className="w-full max-w-sm space-y-4 rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] p-5 shadow-xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between">
              <h2 className="text-sm font-semibold">Atribuir a aluno</h2>
              <button
                type="button"
                onClick={() => setAssignSource(null)}
                className="rounded-md p-1 text-[var(--app-fg-muted)] hover:bg-[var(--app-surface-muted)]"
                aria-label="Fechar"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <p className="text-xs text-[var(--app-fg-muted)]">
              Uma cópia de{" "}
              <span className="font-medium text-[var(--app-fg)]">
                {assignSource.title}
              </span>{" "}
              será atribuída ao aluno selecionado.
            </p>

            <label className="block text-xs">
              <span className="text-[var(--app-fg-muted)]">Aluno</span>
              <select
                required
                value={assignStudentId}
                onChange={(e) => setAssignStudentId(e.target.value)}
                className="mt-1 h-9 w-full rounded-md border border-[var(--app-border)] bg-[var(--app-bg)] px-2.5 text-sm focus:border-vitta-blue focus:outline-none"
              >
                {students.map((student) => (
                  <option key={student.id} value={student.id}>
                    {student.full_name}
                    {student.handle ? ` (@${student.handle})` : ""}
                  </option>
                ))}
              </select>
            </label>

            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setAssignSource(null)}
                className="rounded-md border border-[var(--app-border)] px-3 py-1.5 text-xs font-medium text-[var(--app-fg-muted)] hover:bg-[var(--app-surface-muted)]"
              >
                Cancelar
              </button>
              <button
                type="submit"
                disabled={assigning}
                className="rounded-md bg-vitta-blue px-3 py-1.5 text-xs font-medium text-white hover:opacity-90 disabled:opacity-60"
              >
                {assigning ? "Atribuindo..." : "Atribuir treino"}
              </button>
            </div>
          </form>
        </div>
      ) : null}
    </div>
  );
}
