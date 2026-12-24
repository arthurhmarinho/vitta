"use client";

import Link from "next/link";
import { useState } from "react";
import { AlertTriangle, ArrowLeft, Dumbbell } from "lucide-react";
import { LoadRpeChart, type LoadRpePoint } from "@/components/charts/load-rpe-chart";
import { formatKg } from "@/lib/format";
import type { StudentProgressData } from "@/lib/progress";

type StudentProgressClientProps = {
  mode: "coach" | "student";
  progress: StudentProgressData;
  basePath: string;
};

const WEEK_OPTIONS = [4, 8, 12, 520] as const;

function formatDeltaKg(value: number): string {
  if (value === 0) return "0 kg";
  const prefix = value > 0 ? "+" : "";
  return `${prefix}${formatKg(value)}`;
}

function formatShortDate(iso: string): string {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return iso.slice(0, 10);
  const day = String(date.getUTCDate()).padStart(2, "0");
  const month = String(date.getUTCMonth() + 1).padStart(2, "0");
  return `${day}/${month}`;
}

export function StudentProgressClient({
  mode,
  progress,
  basePath,
}: StudentProgressClientProps) {
  const [selectedExerciseId, setSelectedExerciseId] = useState<string>(
    progress.exercises[0]?.exercise_id ?? ""
  );

  const selectedExercise =
    progress.exercises.find((item) => item.exercise_id === selectedExerciseId) ??
    progress.exercises[0] ??
    null;

  const isCoach = mode === "coach";
  const accent = isCoach ? "blue" : "orange";

  const chartPoints: LoadRpePoint[] = selectedExercise
    ? selectedExercise.series.map((point) => ({
        label: point.date_label,
        loadKg: point.max_load_kg,
        rpe: point.avg_rpe,
      }))
    : [];

  const suggestionNote =
    isCoach && selectedExercise?.suggested_next_load_kg !== null
      ? selectedExercise?.suggested_next_load_kg !== undefined
        ? `Sugestão: ${formatKg(selectedExercise.suggested_next_load_kg)} — ${selectedExercise.suggestion_reason ?? ""}`
        : undefined
      : undefined;

  const highlights = progress.exercises.slice(0, 4);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div className="space-y-1">
          {isCoach ? (
            <Link
              href="/app"
              className="inline-flex items-center gap-1 text-xs text-[var(--app-fg-muted)] transition-colors hover:text-[var(--app-fg)]"
            >
              <ArrowLeft className="h-3.5 w-3.5" />
              Voltar para turma
            </Link>
          ) : null}
          <h1 className="text-xl font-semibold leading-[1.25] tracking-[-0.015em]">
            {isCoach ? progress.student.full_name : "Seu progresso"}
          </h1>
          <p className="text-xs text-[var(--app-fg-muted)]">
            {isCoach
              ? `${progress.student.handle ? `@${progress.student.handle} · ` : ""}Meta: ${progress.student.weekly_goal} treinos/semana`
              : "Evolução de carga, esforço percebido e caderno de séries."}
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <div className="inline-flex items-center gap-1 rounded-md border border-[var(--app-border)] bg-[var(--app-surface)] p-0.5 text-xs">
            {WEEK_OPTIONS.map((w) => {
              const active = progress.weeks === w;
              return (
                <Link
                  key={w}
                  href={`${basePath}?weeks=${w}`}
                  className={`rounded px-2.5 py-1 font-mono tabular-nums transition-colors ${
                    active
                      ? "bg-[var(--app-surface-muted)] font-medium text-[var(--app-fg)]"
                      : "text-[var(--app-fg-muted)] hover:text-[var(--app-fg)]"
                  }`}
                >
                  {w === 520 ? "Tudo" : `${w} sem`}
                </Link>
              );
            })}
          </div>

          <Link
            href={isCoach ? `/app/alunos/${progress.student.id}/importar` : "/app/importar"}
            className="inline-flex h-8 items-center rounded-md border border-[var(--app-border)] bg-[var(--app-surface)] px-3 text-xs font-medium transition-colors hover:bg-[var(--app-surface-muted)]"
          >
            Importar treinos
          </Link>

          {isCoach ? (
            <Link
              href={`/app/treinos/novo?student=${progress.student.id}`}
              className="inline-flex h-8 items-center gap-1.5 rounded-md bg-vitta-blue px-3 text-xs font-medium text-white transition-opacity hover:opacity-90"
            >
              <Dumbbell className="h-3.5 w-3.5" />
              Montar próximo treino
            </Link>
          ) : null}
        </div>
      </div>

      {progress.exercises.length === 0 ? (
        <section className="rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] px-6 py-14 text-center">
          <p className="text-sm font-medium text-[var(--app-fg)]">
            Nenhuma sessão concluída neste período
          </p>
          <p className="mx-auto mt-1.5 max-w-md text-xs text-[var(--app-fg-muted)]">
            Assim que {isCoach ? "o aluno sincronizar o primeiro treino" : "você sincronizar seu primeiro treino"} pelo app Android, os gráficos de Carga × PSE e o caderno aparecerão aqui.
          </p>
        </section>
      ) : (
        <div className="grid grid-cols-1 gap-5 lg:grid-cols-12">
          <div className="space-y-5 lg:col-span-8">
            {selectedExercise ? (
              <>
                <LoadRpeChart
                  title={selectedExercise.name}
                  points={chartPoints}
                  accent={accent}
                  comparison={`${formatKg(selectedExercise.first_load_kg)} → ${formatKg(selectedExercise.latest_load_kg)}`}
                  summaryDelta={formatDeltaKg(selectedExercise.delta_kg)}
                  footerNote={suggestionNote}
                  headerTabs={progress.exercises.map((exercise) => {
                    const active = exercise.exercise_id === selectedExercise.exercise_id;
                    return (
                      <button
                        key={exercise.exercise_id}
                        type="button"
                        onClick={() => setSelectedExerciseId(exercise.exercise_id)}
                        className={`shrink-0 rounded-md px-2.5 py-1 text-xs font-medium transition-colors ${
                          active
                            ? "bg-[var(--app-surface-muted)] text-[var(--app-fg)]"
                            : "text-[var(--app-fg-muted)] hover:text-[var(--app-fg)]"
                        }`}
                      >
                        {exercise.name}
                      </button>
                    );
                  })}
                />

                <section className="rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)]">
                  <div className="flex items-center justify-between border-b border-[var(--app-border)] px-5 py-3">
                    <h2 className="text-sm font-semibold">Caderno do exercício</h2>
                    <span className="font-mono text-xs text-[var(--app-fg-muted)] tabular-nums">
                      {selectedExercise.sessions_count}{" "}
                      {selectedExercise.sessions_count === 1 ? "sessão" : "sessões"}
                    </span>
                  </div>

                  <div className="overflow-x-auto">
                    <table className="w-full text-left text-xs">
                      <thead className="border-b border-[var(--app-border)] text-[var(--app-fg-muted)]">
                        <tr>
                          <th className="px-5 py-2.5 font-medium">Data</th>
                          <th className="px-3 py-2.5 font-medium">Carga máx.</th>
                          <th className="px-3 py-2.5 font-medium">Séries (carga × reps · PSE)</th>
                          <th className="px-3 py-2.5 font-medium">PSE médio</th>
                          <th className="px-5 py-2.5 font-medium">Notas</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-[var(--app-border)]">
                        {selectedExercise.series
                          .slice()
                          .reverse()
                          .map((entry) => {
                            const notes = entry.sets
                              .map((s) => s.notes)
                              .filter((n): n is string => Boolean(n))
                              .join(" · ");
                            return (
                              <tr key={entry.session_id}>
                                <td className="whitespace-nowrap px-5 py-3 font-mono tabular-nums text-[var(--app-fg)]">
                                  {entry.date_label}
                                </td>
                                <td className="whitespace-nowrap px-3 py-3 font-mono font-medium tabular-nums text-[var(--app-fg)]">
                                  {formatKg(entry.max_load_kg)}
                                </td>
                                <td className="px-3 py-3">
                                  <div className="flex flex-wrap gap-1.5">
                                    {entry.sets.map((set) => (
                                      <span
                                        key={set.set_number}
                                        className="rounded border border-[var(--app-border)] bg-[var(--app-bg)] px-2 py-0.5 font-mono tabular-nums text-[var(--app-fg)]"
                                      >
                                        {set.set_number}ª {formatKg(set.load_kg)} × {set.reps || "—"}
                                        {set.rpe !== null ? ` · PSE ${set.rpe}` : ""}
                                      </span>
                                    ))}
                                  </div>
                                </td>
                                <td className="whitespace-nowrap px-3 py-3 font-mono tabular-nums text-[var(--app-fg-muted)]">
                                  {entry.avg_rpe !== null
                                    ? entry.avg_rpe.toFixed(1).replace(".", ",")
                                    : "—"}
                                </td>
                                <td className="px-5 py-3 text-[var(--app-fg-muted)]">
                                  {notes || "—"}
                                </td>
                              </tr>
                            );
                          })}
                      </tbody>
                    </table>
                  </div>
                </section>
              </>
            ) : null}
          </div>

          <aside className="space-y-5 lg:col-span-4">
            <section className="rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
              <div className="flex items-baseline justify-between gap-2">
                <h2 className="text-sm font-semibold">Consistência (4 semanas)</h2>
                <span className="font-mono text-xs text-[var(--app-fg-muted)] tabular-nums">
                  {progress.consistency.completed_sessions} de{" "}
                  {progress.consistency.target_sessions}
                </span>
              </div>

              <div className="mt-4 grid grid-cols-7 gap-1.5">
                {progress.consistency.days.map((day) => (
                  <div
                    key={day.date}
                    title={`${formatShortDate(day.date)}${day.done ? " — treino concluído" : ""}`}
                    className={`aspect-square rounded-[4px] ${
                      day.done
                        ? isCoach
                          ? "bg-vitta-blue"
                          : "bg-vitta-orange"
                        : "bg-[var(--app-surface-muted)]"
                    }`}
                  />
                ))}
              </div>
              <p className="mt-3 text-[11px] text-[var(--app-fg-muted)]">
                Últimos 28 dias em ordem cronológica.
              </p>
            </section>

            <section className="rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
              <h2 className="text-sm font-semibold">Destaques de carga</h2>
              <ul className="mt-3 divide-y divide-[var(--app-border)]">
                {highlights.map((item) => (
                  <li
                    key={item.exercise_id}
                    className="flex items-center justify-between gap-3 py-2.5 text-xs first:pt-0 last:pb-0"
                  >
                    <button
                      type="button"
                      onClick={() => setSelectedExerciseId(item.exercise_id)}
                      className="min-w-0 flex-1 text-left"
                    >
                      <p className="truncate font-medium text-[var(--app-fg)] hover:underline">
                        {item.name}
                      </p>
                      <p className="font-mono text-[11px] text-[var(--app-fg-muted)] tabular-nums">
                        {formatKg(item.first_load_kg)} → {formatKg(item.latest_load_kg)}
                      </p>
                    </button>
                    <span
                      className={`shrink-0 rounded px-1.5 py-0.5 font-mono text-[11px] font-medium tabular-nums ${
                        item.delta_kg > 0
                          ? "bg-emerald-500/10 text-emerald-700 dark:text-emerald-400"
                          : "bg-[var(--app-surface-muted)] text-[var(--app-fg-muted)]"
                      }`}
                    >
                      {formatDeltaKg(item.delta_kg)}
                    </span>
                  </li>
                ))}
              </ul>
            </section>

            {progress.recent_alerts.length > 0 ? (
              <section className="rounded-xl border border-[var(--app-border)] border-l-2 border-l-vitta-orange bg-[var(--app-surface)] p-5">
                <div className="flex items-center gap-1.5 text-sm font-semibold">
                  <AlertTriangle className="h-4 w-4 text-vitta-orange" />
                  <h2>Alertas de dor</h2>
                </div>
                <ul className="mt-3 space-y-2.5 text-xs">
                  {progress.recent_alerts.map((alert) => (
                    <li key={alert.session_id} className="space-y-0.5">
                      <p className="font-medium text-[var(--app-fg)]">
                        {alert.title} ·{" "}
                        <span className="font-mono font-normal text-[var(--app-fg-muted)] tabular-nums">
                          {formatShortDate(alert.started_at)}
                        </span>
                      </p>
                      <p className="text-[var(--app-fg-muted)]">
                        {alert.pain_note ?? "Sinalizado sem observação adicional."}
                      </p>
                    </li>
                  ))}
                </ul>
              </section>
            ) : null}
          </aside>
        </div>
      )}
    </div>
  );
}
