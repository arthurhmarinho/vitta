"use client";

import Link from "next/link";
import { useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import { ArrowDown, ArrowLeft, ArrowUp, Plus, Search, Trash2 } from "lucide-react";
import { PrescriptionFields } from "@/components/workouts/prescription-fields";
import type { HydratedWorkout } from "@/lib/api/workouts";
import { titleKey } from "@/lib/format";
import { parsePrescription, toPrescriptionDraft, type PrescriptionDraft } from "@/lib/prescription";
import type { ExerciseRow } from "@/lib/supabase/types";
import type { StudentOption } from "@/lib/workout-groups";

type DraftExercise = {
  key: string;
  exercise_id: string;
  name: string;
  muscle_group: string;
  prescription: PrescriptionDraft;
};

type WorkoutBuilderClientProps = {
  exercisesCatalog: ExerciseRow[];
  students: StudentOption[];
  initialWorkout?: HydratedWorkout;
  initialStudentId?: string | null;
};

export function WorkoutBuilderClient({
  exercisesCatalog,
  students,
  initialWorkout,
  initialStudentId,
}: WorkoutBuilderClientProps) {
  const router = useRouter();
  const isEditing = Boolean(initialWorkout);

  const [title, setTitle] = useState(initialWorkout?.title ?? "");
  const [studentId, setStudentId] = useState<string>(
    initialWorkout?.student_id ?? initialStudentId ?? ""
  );
  const [coachNote, setCoachNote] = useState(initialWorkout?.coach_note ?? "");
  const [estimatedMinutes, setEstimatedMinutes] = useState(
    initialWorkout?.estimated_minutes?.toString() ?? ""
  );
  const [isActive, setIsActive] = useState(initialWorkout?.is_active ?? true);
  const [items, setItems] = useState<DraftExercise[]>(
    () =>
      initialWorkout?.exercises.map((item, idx) => ({
        key: `${item.id}-${idx}`,
        exercise_id: item.exercise_id,
        name: item.exercise?.name ?? "Exercício",
        muscle_group: item.exercise?.muscle_group ?? "",
        prescription: toPrescriptionDraft(item),
      })) ?? []
  );

  const returnTo = studentId ? `/app/alunos/${studentId}?aba=treinos` : "/app/treinos";

  const [catalogSearch, setCatalogSearch] = useState("");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const filteredCatalog = useMemo(() => {
    const q = titleKey(catalogSearch);
    if (!q) return exercisesCatalog;
    return exercisesCatalog.filter(
      (ex) => titleKey(ex.name).includes(q) || titleKey(ex.muscle_group).includes(q)
    );
  }, [exercisesCatalog, catalogSearch]);

  function addExercise(ex: ExerciseRow) {
    setItems((prev) => [
      ...prev,
      {
        key: `${ex.id}-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
        exercise_id: ex.id,
        name: ex.name,
        muscle_group: ex.muscle_group,
        prescription: {
          target_sets: "3",
          target_reps: "10",
          target_load_kg: "",
          target_rpe: "8",
          rest_seconds: "90",
          notes: "",
        },
      },
    ]);
  }

  function updateItem(key: string, patch: Partial<DraftExercise>) {
    setItems((prev) =>
      prev.map((item) => (item.key === key ? { ...item, ...patch } : item))
    );
  }

  function removeItem(key: string) {
    setItems((prev) => prev.filter((item) => item.key !== key));
  }

  function moveItem(index: number, direction: -1 | 1) {
    const nextIndex = index + direction;
    if (nextIndex < 0 || nextIndex >= items.length) return;
    setItems((prev) => {
      const next = [...prev];
      const [moved] = next.splice(index, 1);
      next.splice(nextIndex, 0, moved);
      return next;
    });
  }

  function parseOptionalNumber(raw: string): number | null {
    const trimmed = raw.trim();
    if (!trimmed) return null;
    const value = Number(trimmed);
    return Number.isFinite(value) ? value : null;
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError(null);

    if (!title.trim()) {
      setError("Informe o título do treino.");
      return;
    }

    if (items.length === 0) {
      setError("Adicione ao menos 1 exercício ao treino.");
      return;
    }

    const exercises = [];
    for (const [idx, item] of items.entries()) {
      const parsed = parsePrescription(item.prescription);
      if (!parsed.ok) {
        setError(`${item.name}: ${parsed.error}`);
        return;
      }
      exercises.push({ exercise_id: item.exercise_id, sort_order: idx, ...parsed.value });
    }

    const payload = {
      title: title.trim(),
      // Na edição o destino não muda: enviar student_id poderia tirar o treino do aluno.
      ...(isEditing ? {} : { student_id: studentId || null }),
      coach_note: coachNote.trim() ? coachNote.trim() : null,
      estimated_minutes: parseOptionalNumber(estimatedMinutes),
      is_active: isActive,
      exercises,
    };

    setSaving(true);
    try {
      const url = initialWorkout
        ? `/api/v1/workouts/${initialWorkout.id}`
        : "/api/v1/workouts";
      const method = initialWorkout ? "PATCH" : "POST";

      const res = await fetch(url, {
        method,
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload),
      });
      const json = await res.json();
      if (!res.ok || !json.ok) {
        setError(json?.error?.message ?? "Não foi possível salvar o treino.");
        return;
      }

      router.push(returnTo);
      router.refresh();
    } catch {
      setError("Erro de rede ao salvar o treino.");
    } finally {
      setSaving(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <Link
            href={returnTo}
            className="rounded-md border border-[var(--app-border)] p-1.5 text-[var(--app-fg-muted)] transition-colors hover:bg-[var(--app-surface-muted)] hover:text-[var(--app-fg)]"
            aria-label="Voltar"
          >
            <ArrowLeft className="h-4 w-4" />
          </Link>
          <div>
            <h1 className="text-xl font-semibold leading-[1.25] tracking-[-0.015em]">
              {isEditing ? "Editar treino" : "Novo treino"}
            </h1>
            <p className="mt-0.5 text-xs text-[var(--app-fg-muted)]">
              Monte exercícios, metas e recado do coach.
            </p>
          </div>
        </div>

        <button
          type="submit"
          disabled={saving}
          className="inline-flex h-8 items-center gap-1.5 rounded-md bg-vitta-blue px-4 text-xs font-medium text-white transition-opacity hover:opacity-90 disabled:opacity-60"
        >
          {saving ? "Salvando..." : isEditing ? "Salvar alterações" : "Salvar treino"}
        </button>
      </div>

      {error ? (
        <p role="alert" className="rounded-lg border border-red-500/20 bg-red-500/10 px-3 py-2 text-xs text-red-600 dark:text-red-400">
          {error}
        </p>
      ) : null}

      <div className="grid gap-6 lg:grid-cols-12">
        <div className="space-y-5 lg:col-span-8">
          <section className="space-y-4 rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
            <div className="grid gap-3 sm:grid-cols-2">
              <label className="block text-xs sm:col-span-2">
                <span className="text-[var(--app-fg-muted)]">Título do treino</span>
                <input
                  required
                  maxLength={120}
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  placeholder="Ex: Inferiores A"
                  className="mt-1 h-9 w-full rounded-md border border-[var(--app-border)] bg-[var(--app-bg)] px-3 text-sm focus:border-vitta-blue focus:outline-none"
                />
              </label>

              {isEditing ? (
                <div className="text-xs">
                  <span className="text-[var(--app-fg-muted)]">Destino</span>
                  <p className="mt-1 flex h-9 items-center text-sm">
                    {initialWorkout?.student_id
                      ? `Enviado para ${initialWorkout.student?.full_name ?? "aluno"}`
                      : "Biblioteca"}
                  </p>
                </div>
              ) : (
                <label className="block text-xs">
                  <span className="text-[var(--app-fg-muted)]">Destino</span>
                  <select
                    value={studentId}
                    onChange={(e) => setStudentId(e.target.value)}
                    className="mt-1 h-9 w-full rounded-md border border-[var(--app-border)] bg-[var(--app-bg)] px-2.5 text-sm focus:border-vitta-blue focus:outline-none"
                  >
                    <option value="">Biblioteca de treinos</option>
                    {students.map((student) => (
                      <option key={student.id} value={student.id}>
                        {student.full_name}
                        {student.handle ? ` (@${student.handle})` : ""}
                      </option>
                    ))}
                  </select>
                </label>
              )}

              <label className="block text-xs">
                <span className="text-[var(--app-fg-muted)]">Duração estimada (min)</span>
                <input
                  type="number"
                  min={5}
                  max={300}
                  value={estimatedMinutes}
                  onChange={(e) => setEstimatedMinutes(e.target.value)}
                  placeholder="55"
                  className="mt-1 h-9 w-full rounded-md border border-[var(--app-border)] bg-[var(--app-bg)] px-3 font-mono text-sm tabular-nums focus:border-vitta-blue focus:outline-none"
                />
              </label>
            </div>

            <label className="block text-xs">
              <span className="text-[var(--app-fg-muted)]">Recado do coach</span>
              <textarea
                rows={2}
                maxLength={500}
                value={coachNote}
                onChange={(e) => setCoachNote(e.target.value)}
                placeholder="Foco técnico, cadência ou orientação para o aluno..."
                className="mt-1 w-full rounded-md border border-[var(--app-border)] bg-[var(--app-bg)] px-3 py-2 text-sm focus:border-vitta-blue focus:outline-none"
              />
            </label>

            {isEditing ? (
              <label className="inline-flex items-center gap-2 text-xs text-[var(--app-fg-muted)]">
                <input
                  type="checkbox"
                  checked={isActive}
                  onChange={(e) => setIsActive(e.target.checked)}
                  className="h-3.5 w-3.5 rounded border-[var(--app-border)] accent-vitta-blue"
                />
                Treino ativo para o aluno
              </label>
            ) : null}
          </section>

          <section className="rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)]">
            <div className="flex items-center justify-between border-b border-[var(--app-border)] px-5 py-3">
              <h2 className="text-sm font-semibold">
                Exercícios ({items.length})
              </h2>
            </div>

            {items.length === 0 ? (
              <p className="px-5 py-10 text-center text-xs text-[var(--app-fg-muted)]">
                Busque e adicione exercícios no painel ao lado.
              </p>
            ) : (
              <ul className="divide-y divide-[var(--app-border)]">
                {items.map((item, idx) => (
                  <li key={item.key} className="space-y-3 p-4">
                    <div className="flex items-center justify-between gap-2">
                      <div className="min-w-0">
                        <p className="truncate text-sm font-medium text-[var(--app-fg)]">
                          <span className="mr-2 font-mono text-xs text-[var(--app-fg-muted)] tabular-nums">
                            {idx + 1}.
                          </span>
                          {item.name}
                        </p>
                        <p className="text-xs text-[var(--app-fg-muted)]">
                          {item.muscle_group}
                        </p>
                      </div>

                      <div className="flex shrink-0 items-center gap-1">
                        <button
                          type="button"
                          disabled={idx === 0}
                          onClick={() => moveItem(idx, -1)}
                          className="rounded p-1 text-[var(--app-fg-muted)] hover:bg-[var(--app-surface-muted)] disabled:opacity-30"
                          aria-label="Mover para cima"
                        >
                          <ArrowUp className="h-3.5 w-3.5" />
                        </button>
                        <button
                          type="button"
                          disabled={idx === items.length - 1}
                          onClick={() => moveItem(idx, 1)}
                          className="rounded p-1 text-[var(--app-fg-muted)] hover:bg-[var(--app-surface-muted)] disabled:opacity-30"
                          aria-label="Mover para baixo"
                        >
                          <ArrowDown className="h-3.5 w-3.5" />
                        </button>
                        <button
                          type="button"
                          onClick={() => removeItem(item.key)}
                          className="rounded p-1 text-[var(--app-fg-muted)] hover:bg-red-500/10 hover:text-red-600"
                          aria-label={`Remover ${item.name}`}
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                        </button>
                      </div>
                    </div>

                    <PrescriptionFields
                      draft={item.prescription}
                      onChange={(patch) =>
                        updateItem(item.key, { prescription: { ...item.prescription, ...patch } })
                      }
                    />
                  </li>
                ))}
              </ul>
            )}
          </section>
        </div>

        <aside className="lg:col-span-4">
          <section className="sticky top-20 rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] p-4">
            <h2 className="text-sm font-semibold">Adicionar exercício</h2>
            <div className="relative mt-2.5">
              <Search className="pointer-events-none absolute left-2.5 top-1/2 h-3.5 w-3.5 -translate-y-1/2 text-[var(--app-fg-muted)]" />
              <input
                type="search"
                value={catalogSearch}
                onChange={(e) => setCatalogSearch(e.target.value)}
                placeholder="Buscar exercício..."
                className="h-8 w-full rounded-md border border-[var(--app-border)] bg-[var(--app-bg)] pl-8 pr-2.5 text-xs focus:border-vitta-blue focus:outline-none"
              />
            </div>

            <ul className="mt-3 max-h-[420px] divide-y divide-[var(--app-border)] overflow-y-auto">
              {filteredCatalog.map((ex) => (
                <li key={ex.id}>
                  <button
                    type="button"
                    onClick={() => addExercise(ex)}
                    className="flex w-full items-center justify-between gap-2 py-2.5 text-left transition-colors hover:bg-[var(--app-surface-muted)]/60"
                  >
                    <div className="min-w-0">
                      <p className="truncate text-xs font-medium text-[var(--app-fg)]">
                        {ex.name}
                      </p>
                      <p className="truncate text-[11px] text-[var(--app-fg-muted)]">
                        {ex.muscle_group}
                      </p>
                    </div>
                    <Plus className="h-3.5 w-3.5 shrink-0 text-vitta-blue" />
                  </button>
                </li>
              ))}
              {filteredCatalog.length === 0 ? (
                <li className="py-6 text-center text-xs text-[var(--app-fg-muted)]">
                  Nenhum exercício encontrado.
                </li>
              ) : null}
            </ul>
          </section>
        </aside>
      </div>
    </form>
  );
}
