"use client";

import { useMemo, useState } from "react";
import { Pencil, Plus, Search, Trash2, X } from "lucide-react";
import type { ExerciseRow } from "@/lib/supabase/types";

type ExercisesClientProps = {
  initialExercises: ExerciseRow[];
  coachId: string;
};

export function ExercisesClient({
  initialExercises,
  coachId,
}: ExercisesClientProps) {
  const [exercises, setExercises] = useState<ExerciseRow[]>(initialExercises);
  const [search, setSearch] = useState("");
  const [muscleFilter, setMuscleFilter] = useState("");
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<ExerciseRow | null>(null);
  const [name, setName] = useState("");
  const [muscleGroup, setMuscleGroup] = useState("");
  const [equipment, setEquipment] = useState("");
  const [notes, setNotes] = useState("");
  const [saving, setSaving] = useState(false);
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [formError, setFormError] = useState<string | null>(null);

  const muscleGroups = useMemo(
    () =>
      Array.from(new Set(exercises.map((ex) => ex.muscle_group))).sort((a, b) =>
        a.localeCompare(b, "pt-BR")
      ),
    [exercises]
  );

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return exercises.filter((ex) => {
      if (muscleFilter && ex.muscle_group !== muscleFilter) return false;
      if (q && !ex.name.toLowerCase().includes(q)) return false;
      return true;
    });
  }, [exercises, search, muscleFilter]);

  function openCreate() {
    setFormError(null);
    setEditing(null);
    setName("");
    setMuscleGroup("");
    setEquipment("");
    setNotes("");
    setModalOpen(true);
  }

  function openEdit(ex: ExerciseRow) {
    setFormError(null);
    setEditing(ex);
    setName(ex.name);
    setMuscleGroup(ex.muscle_group);
    setEquipment(ex.equipment ?? "");
    setNotes(ex.notes ?? "");
    setModalOpen(true);
  }

  function sortExercises(list: ExerciseRow[]) {
    return [...list].sort((a, b) => {
      const groupCmp = a.muscle_group.localeCompare(b.muscle_group, "pt-BR");
      if (groupCmp !== 0) return groupCmp;
      return a.name.localeCompare(b.name, "pt-BR");
    });
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setFormError(null);
    setSaving(true);

    const payload = {
      name: name.trim(),
      muscle_group: muscleGroup.trim(),
      equipment: equipment.trim() ? equipment.trim() : null,
      notes: notes.trim() ? notes.trim() : null,
    };

    try {
      const url = editing ? `/api/v1/exercises/${editing.id}` : "/api/v1/exercises";
      const method = editing ? "PATCH" : "POST";

      const res = await fetch(url, {
        method,
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload),
      });
      const json = await res.json();
      if (!res.ok || !json.ok) {
        setFormError(json?.error?.message ?? "Não foi possível salvar o exercício.");
        return;
      }

      const saved: ExerciseRow = json.data.exercise;
      setExercises((prev) =>
        sortExercises(
          editing
            ? prev.map((item) => (item.id === saved.id ? saved : item))
            : [...prev, saved]
        )
      );
      setModalOpen(false);
    } catch {
      setFormError("Erro de rede ao salvar exercício.");
    } finally {
      setSaving(false);
    }
  }

  async function handleDelete(ex: ExerciseRow) {
    setError(null);
    setDeletingId(ex.id);
    try {
      const res = await fetch(`/api/v1/exercises/${ex.id}`, {
        method: "DELETE",
      });
      const json = await res.json();
      if (!res.ok || !json.ok) {
        setError(json?.error?.message ?? "Não foi possível excluir o exercício.");
        return;
      }
      setExercises((prev) => prev.filter((item) => item.id !== ex.id));
    } catch {
      setError("Erro de rede ao excluir exercício.");
    } finally {
      setDeletingId(null);
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold leading-[1.25] tracking-[-0.015em]">
            Biblioteca
          </h1>
          <p className="mt-0.5 text-xs text-[var(--app-fg-muted)]">
            Exercícios base do Vitta e exercícios personalizados da sua consultoria.
          </p>
        </div>

        <button
          type="button"
          onClick={openCreate}
          className="inline-flex h-8 items-center gap-1.5 rounded-md bg-vitta-blue px-3 text-xs font-medium text-white transition-opacity hover:opacity-90"
        >
          <Plus className="h-3.5 w-3.5" />
          Novo exercício
        </button>
      </div>

      <div className="flex flex-wrap items-center gap-2">
        <div className="relative flex-1 min-w-[200px]">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-3.5 w-3.5 -translate-y-1/2 text-[var(--app-fg-muted)]" />
          <input
            type="search"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Buscar exercício..."
            className="h-9 w-full rounded-md border border-[var(--app-border)] bg-[var(--app-surface)] pl-8 pr-3 text-sm focus:border-vitta-blue focus:outline-none"
          />
        </div>
        <select
          value={muscleFilter}
          onChange={(e) => setMuscleFilter(e.target.value)}
          aria-label="Filtrar por grupo muscular"
          className="h-9 rounded-md border border-[var(--app-border)] bg-[var(--app-surface)] px-3 text-xs text-[var(--app-fg)] focus:border-vitta-blue focus:outline-none"
        >
          <option value="">Todos os grupos</option>
          {muscleGroups.map((group) => (
            <option key={group} value={group}>
              {group}
            </option>
          ))}
        </select>
      </div>

      {error ? (
        <p className="rounded-lg border border-red-500/20 bg-red-500/10 px-3 py-2 text-xs text-red-600 dark:text-red-400">
          {error}
        </p>
      ) : null}

      <section className="rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)]">
        {filtered.length === 0 ? (
          <p className="px-6 py-12 text-center text-xs text-[var(--app-fg-muted)]">
            Nenhum exercício encontrado para esse filtro.
          </p>
        ) : (
          <ul className="divide-y divide-[var(--app-border)]">
            {filtered.map((ex) => {
              const isOwn = ex.coach_id === coachId;
              return (
                <li
                  key={ex.id}
                  className="flex items-center justify-between gap-3 px-4 py-3 hover:bg-[var(--app-surface-muted)]/40"
                >
                  <div className="min-w-0">
                    <div className="flex items-center gap-2">
                      <p className="truncate text-sm font-medium text-[var(--app-fg)]">
                        {ex.name}
                      </p>
                      <span
                        className={`shrink-0 rounded px-1.5 py-0.5 text-[11px] font-medium ${
                          isOwn
                            ? "bg-vitta-blue/10 text-vitta-blue"
                            : "bg-[var(--app-surface-muted)] text-[var(--app-fg-muted)]"
                        }`}
                      >
                        {isOwn ? "Meu" : "Base"}
                      </span>
                    </div>
                    <p className="mt-0.5 truncate text-xs text-[var(--app-fg-muted)]">
                      {ex.muscle_group}
                      {ex.equipment ? ` · ${ex.equipment}` : ""}
                      {ex.notes ? ` · ${ex.notes}` : ""}
                    </p>
                  </div>

                  {isOwn ? (
                    <div className="flex shrink-0 items-center gap-1">
                      <button
                        type="button"
                        onClick={() => openEdit(ex)}
                        className="rounded-md p-1.5 text-[var(--app-fg-muted)] transition-colors hover:bg-[var(--app-surface-muted)] hover:text-[var(--app-fg)]"
                        aria-label={`Editar ${ex.name}`}
                      >
                        <Pencil className="h-3.5 w-3.5" />
                      </button>
                      <button
                        type="button"
                        disabled={deletingId === ex.id}
                        onClick={() => handleDelete(ex)}
                        className="rounded-md p-1.5 text-[var(--app-fg-muted)] transition-colors hover:bg-red-500/10 hover:text-red-600 disabled:opacity-50"
                        aria-label={`Excluir ${ex.name}`}
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  ) : null}
                </li>
              );
            })}
          </ul>
        )}
      </section>

      {modalOpen ? (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4 backdrop-blur-[1px]"
          role="dialog"
          aria-modal="true"
          aria-label={editing ? "Editar exercício" : "Novo exercício"}
          onClick={() => setModalOpen(false)}
        >
          <form
            onSubmit={handleSubmit}
            className="w-full max-w-md space-y-4 rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] p-5 shadow-xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between">
              <h2 className="text-sm font-semibold">
                {editing ? "Editar exercício" : "Novo exercício"}
              </h2>
              <button
                type="button"
                onClick={() => setModalOpen(false)}
                className="rounded-md p-1 text-[var(--app-fg-muted)] hover:bg-[var(--app-surface-muted)]"
                aria-label="Fechar"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <label className="block text-xs">
              <span className="text-[var(--app-fg-muted)]">Nome</span>
              <input
                required
                minLength={2}
                maxLength={120}
                value={name}
                onChange={(e) => setName(e.target.value)}
                placeholder="Ex: Elevação pélvica na máquina"
                className="mt-1 w-full rounded-md border border-[var(--app-border)] bg-[var(--app-bg)] px-2.5 py-1.5 text-sm focus:border-vitta-blue focus:outline-none"
              />
            </label>

            <div className="grid grid-cols-2 gap-3">
              <label className="block text-xs">
                <span className="text-[var(--app-fg-muted)]">Grupo muscular</span>
                <input
                  required
                  minLength={2}
                  maxLength={60}
                  value={muscleGroup}
                  onChange={(e) => setMuscleGroup(e.target.value)}
                  placeholder="Ex: Glúteos"
                  className="mt-1 w-full rounded-md border border-[var(--app-border)] bg-[var(--app-bg)] px-2.5 py-1.5 text-sm focus:border-vitta-blue focus:outline-none"
                />
              </label>

              <label className="block text-xs">
                <span className="text-[var(--app-fg-muted)]">Equipamento</span>
                <input
                  maxLength={80}
                  value={equipment}
                  onChange={(e) => setEquipment(e.target.value)}
                  placeholder="Ex: Máquina"
                  className="mt-1 w-full rounded-md border border-[var(--app-border)] bg-[var(--app-bg)] px-2.5 py-1.5 text-sm focus:border-vitta-blue focus:outline-none"
                />
              </label>
            </div>

            <label className="block text-xs">
              <span className="text-[var(--app-fg-muted)]">Observações</span>
              <textarea
                rows={2}
                maxLength={500}
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                placeholder="Dica de execução opcional..."
                className="mt-1 w-full rounded-md border border-[var(--app-border)] bg-[var(--app-bg)] px-2.5 py-1.5 text-sm focus:border-vitta-blue focus:outline-none"
              />
            </label>

            {formError ? (
              <p className="text-xs text-red-600 dark:text-red-400">{formError}</p>
            ) : null}

            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setModalOpen(false)}
                className="rounded-md border border-[var(--app-border)] px-3 py-1.5 text-xs font-medium text-[var(--app-fg-muted)] hover:bg-[var(--app-surface-muted)]"
              >
                Cancelar
              </button>
              <button
                type="submit"
                disabled={saving}
                className="rounded-md bg-vitta-blue px-3 py-1.5 text-xs font-medium text-white hover:opacity-90 disabled:opacity-60"
              >
                {saving ? "Salvando..." : editing ? "Salvar alterações" : "Criar exercício"}
              </button>
            </div>
          </form>
        </div>
      ) : null}
    </div>
  );
}
