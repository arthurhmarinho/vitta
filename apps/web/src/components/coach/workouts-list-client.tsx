"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { Plus, Search, X } from "lucide-react";
import { CoachWorkoutBlocks } from "@/components/coach/coach-workout-blocks";
import type { HydratedWorkout } from "@/lib/api/workouts";
import { titleKey } from "@/lib/format";
import { filterWorkouts, groupByStudent, type StudentOption } from "@/lib/workout-groups";

type WorkoutsListClientProps = {
  initialWorkouts: HydratedWorkout[];
  students: StudentOption[];
};

const TABS = [
  ["biblioteca", "Biblioteca"],
  ["enviados", "Enviados"],
] as const;

export function WorkoutsListClient({ initialWorkouts, students }: WorkoutsListClientProps) {
  const router = useRouter();
  const params = useSearchParams();
  const tab = params.get("aba") === "enviados" ? "enviados" : "biblioteca";
  const preselected = students.find((s) => s.id === params.get("aluno"))?.id;

  const [workouts, setWorkouts] = useState(initialWorkouts);
  const [query, setQuery] = useState("");
  const [sendSource, setSendSource] = useState<HydratedWorkout | null>(null);
  const [sendStudentId, setSendStudentId] = useState("");
  const [sending, setSending] = useState(false);
  const [sendError, setSendError] = useState<string | null>(null);
  const [sent, setSent] = useState<{ id: string; text: string } | null>(null);

  const matches = new Set(filterWorkouts(workouts, query).map((w) => w.id));
  const isHidden = (id: string) => !matches.has(id);
  const library = workouts
    .filter((w) => !w.student_id)
    .sort((a, b) => a.title.localeCompare(b.title, "pt-BR"));
  const { groups, archived } = groupByStudent(workouts, students);
  const sentCount = workouts.length - library.length;
  const list = tab === "biblioteca" ? library : workouts.filter((w) => w.student_id);
  const nothingFound = query.trim() !== "" && !list.some((w) => matches.has(w.id));

  const sendName = students.find((s) => s.id === sendStudentId)?.full_name;
  const duplicated =
    sendSource !== null &&
    workouts.some((w) => w.student_id === sendStudentId && titleKey(w.title) === titleKey(sendSource.title));

  useEffect(() => {
    if (sent && tab === "enviados") {
      document.getElementById(`treino-${sent.id}`)?.scrollIntoView({ block: "start" });
    }
  }, [sent, tab]);

  const blockProps = {
    isHidden,
    onChange: (workout: HydratedWorkout) =>
      setWorkouts((prev) => prev.map((w) => (w.id === workout.id ? { ...w, ...workout, student: w.student } : w))),
    onCreated: (workout: HydratedWorkout) => setWorkouts((prev) => [workout, ...prev]),
    onRemoved: (id: string) => setWorkouts((prev) => prev.filter((w) => w.id !== id)),
  };

  function openSend(workout: HydratedWorkout) {
    setSendError(null);
    setSendStudentId(preselected ?? students[0].id);
    setSendSource(workout);
  }

  async function handleSend(e: React.FormEvent) {
    e.preventDefault();
    if (!sendSource || !sendStudentId) return;
    setSendError(null);
    setSending(true);
    try {
      const res = await fetch(`/api/v1/workouts/${sendSource.id}/assign`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ student_id: sendStudentId }),
      });
      const json = await res.json();
      if (!res.ok || !json.ok) {
        setSendError(json?.error?.message ?? "Não foi possível enviar o treino.");
        return;
      }
      const copy: HydratedWorkout = json.data.workout;
      setWorkouts((prev) => [copy, ...prev]);
      if (filterWorkouts([copy], query).length === 0) setQuery("");
      setSent({
        id: copy.id,
        text: `Enviado para ${sendName ?? "o aluno"}. O aluno já vê o treino; ajuste os detalhes abaixo.`,
      });
      setSendSource(null);
      window.history.pushState(null, "", "?aba=enviados");
      router.refresh();
    } catch {
      setSendError("Erro de rede ao enviar o treino.");
    } finally {
      setSending(false);
    }
  }

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold leading-[1.25] tracking-[-0.015em]">Treinos</h1>
          <p className="mt-0.5 text-xs text-[var(--app-fg-muted)]">
            Monte na biblioteca e envie uma cópia para cada aluno.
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

      <div className="flex flex-wrap items-center gap-3">
        <div className="inline-flex items-center gap-1 rounded-md bg-[var(--app-surface-muted)] p-0.5 text-xs">
          {TABS.map(([id, label]) => (
            <button
              key={id}
              type="button"
              aria-pressed={tab === id}
              onClick={() => window.history.pushState(null, "", `?aba=${id}`)}
              className={`rounded px-2.5 py-1.5 font-medium transition-colors ${
                tab === id
                  ? "bg-[var(--app-surface)] text-[var(--app-fg)] shadow-sm"
                  : "text-[var(--app-fg-muted)] hover:text-[var(--app-fg)]"
              }`}
            >
              {label} ({id === "biblioteca" ? library.length : sentCount})
            </button>
          ))}
        </div>
        <div className="relative min-w-0 flex-1 basis-56">
          <Search className="pointer-events-none absolute left-2.5 top-1/2 h-3.5 w-3.5 -translate-y-1/2 text-[var(--app-fg-muted)]" />
          <input
            type="search"
            aria-label="Buscar treino"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Treino, aluno ou exercício"
            className="h-9 w-full rounded-md border border-[var(--app-border)] bg-[var(--app-surface)] pl-8 pr-2.5 text-base focus:border-vitta-blue focus:outline-none sm:h-8 sm:text-xs"
          />
        </div>
      </div>

      {nothingFound ? (
        <p role="status" className="px-1 py-6 text-center text-sm text-[var(--app-fg-muted)]">
          Nenhum treino encontrado para &quot;{query.trim()}&quot;.
        </p>
      ) : null}

      {list.length === 0 && !nothingFound ? (
        <div className="rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] px-6 py-12 text-center">
          <p className="text-sm text-[var(--app-fg-muted)]">
            {tab === "biblioteca"
              ? "A biblioteca guarda treinos prontos para você enviar a quantos alunos quiser."
              : "Nenhum treino enviado ainda. Envie um da biblioteca ou monte um para o aluno."}
          </p>
          <Link
            href="/app/treinos/novo"
            className="mt-4 inline-flex h-8 items-center gap-1.5 rounded-md bg-vitta-blue px-3 text-xs font-medium text-white hover:opacity-90"
          >
            <Plus className="h-3.5 w-3.5" />
            Criar treino
          </Link>
        </div>
      ) : null}

      <div hidden={tab !== "biblioteca"}>
        <CoachWorkoutBlocks
          workouts={library}
          onSend={students.length > 0 ? openSend : undefined}
          {...blockProps}
        />
      </div>

      <div hidden={tab !== "enviados"} className="space-y-6">
        {groups.map(({ student, workouts: items }) => (
          <section key={student.id} hidden={!items.some((w) => matches.has(w.id))} className="space-y-2">
            <div className="flex flex-wrap items-baseline justify-between gap-2 px-1">
              <h2 className="min-w-0 text-sm font-semibold">
                {student.full_name}
                <span className="ml-2 text-xs font-normal text-[var(--app-fg-muted)]">
                  {student.handle ? `@${student.handle} · ` : ""}
                  {items.length} {items.length === 1 ? "treino" : "treinos"}
                </span>
              </h2>
              <Link href={`/app/alunos/${student.id}?aba=treinos`} className="text-xs font-medium text-vitta-blue hover:underline">
                Ver aluno
              </Link>
            </div>
            <CoachWorkoutBlocks workouts={items} openId={sent?.id} notice={sent} {...blockProps} />
          </section>
        ))}
        {archived.length > 0 ? (
          <section hidden={!archived.some((w) => matches.has(w.id))} className="space-y-2">
            <h2 className="px-1 text-sm font-semibold">Alunos arquivados</h2>
            <CoachWorkoutBlocks workouts={archived} archived {...blockProps} />
          </section>
        ) : null}
      </div>

      {sendSource ? (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4 backdrop-blur-[1px]"
          role="dialog"
          aria-modal="true"
          aria-label="Enviar treino para aluno"
          onClick={() => setSendSource(null)}
          onKeyDown={(e) => {
            if (e.key === "Escape") setSendSource(null);
          }}
        >
          <form
            onSubmit={handleSend}
            className="w-full max-w-sm space-y-4 rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] p-5 shadow-xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between">
              <h2 className="text-sm font-semibold">Enviar para aluno</h2>
              <button
                type="button"
                onClick={() => setSendSource(null)}
                className="rounded-md p-1 text-[var(--app-fg-muted)] hover:bg-[var(--app-surface-muted)]"
                aria-label="Fechar"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <p className="text-xs text-[var(--app-fg-muted)]">
              Uma cópia de <span className="font-medium text-[var(--app-fg)]">{sendSource.title}</span> será
              enviada ao aluno selecionado.
            </p>

            <label className="block text-xs">
              <span className="text-[var(--app-fg-muted)]">Aluno</span>
              <select
                required
                autoFocus
                value={sendStudentId}
                onChange={(e) => setSendStudentId(e.target.value)}
                className="mt-1 h-9 w-full rounded-md border border-[var(--app-border)] bg-[var(--app-bg)] px-2.5 text-base focus:border-vitta-blue focus:outline-none sm:text-sm"
              >
                {students.map((student) => (
                  <option key={student.id} value={student.id}>
                    {student.full_name}
                    {student.handle ? ` (@${student.handle})` : ""}
                  </option>
                ))}
              </select>
            </label>

            {duplicated ? (
              <p className="text-xs text-amber-700 dark:text-amber-400">
                {sendName} já tem um treino com este título. No progresso, os dois aparecem juntos.
              </p>
            ) : null}
            {sendError ? (
              <p role="alert" className="text-xs text-red-600 dark:text-red-400">
                {sendError}
              </p>
            ) : null}

            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setSendSource(null)}
                className="rounded-md border border-[var(--app-border)] px-3 py-1.5 text-xs font-medium text-[var(--app-fg-muted)] hover:bg-[var(--app-surface-muted)]"
              >
                Cancelar
              </button>
              <button
                type="submit"
                disabled={sending}
                className="rounded-md bg-vitta-blue px-3 py-1.5 text-xs font-medium text-white hover:opacity-90 disabled:opacity-60"
              >
                {sending ? "Enviando..." : "Enviar treino"}
              </button>
            </div>
          </form>
        </div>
      ) : null}
    </div>
  );
}
