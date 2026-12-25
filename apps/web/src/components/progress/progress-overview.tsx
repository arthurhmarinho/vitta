"use client";

import { AlertTriangle, ChevronRight } from "lucide-react";
import {
  CARD,
  DeltaBadge,
  LevelTitle,
  ProgressLink,
  SummaryStats,
} from "@/components/progress/progress-parts";
import { formatDay, formatKg, formatPct, formatRpe } from "@/lib/format";
import type { StudentProgressData } from "@/lib/progress";
import { progressHref } from "@/lib/progress-view";

type ProgressOverviewProps = {
  progress: StudentProgressData;
  basePath: string;
  isCoach: boolean;
};

export function ProgressOverview({ progress, basePath, isCoach }: ProgressOverviewProps) {
  const { weeks, consistency } = progress;

  return (
    <div className="grid grid-cols-1 gap-5 lg:grid-cols-12">
      <div className="min-w-0 space-y-5 lg:col-span-8">
        <LevelTitle>Visão geral</LevelTitle>
        <SummaryStats summary={progress.summary} />

        <section className="space-y-2">
          <h3 className="text-sm font-semibold">Treinos</h3>
          <ul className="space-y-2">
            {progress.workouts.map((workout) => (
              <li key={workout.key}>
                <ProgressLink
                  href={progressHref(basePath, { weeks, treino: workout.key })}
                  className={`${CARD} flex items-center justify-between gap-3 px-4 py-3 transition-colors hover:bg-[var(--app-surface-muted)]`}
                >
                  <span className="min-w-0 space-y-1">
                    <span className="block break-words text-sm font-medium">{workout.title}</span>
                    <span className="block font-mono text-[11px] text-[var(--app-fg-muted)] tabular-nums">
                      {formatPct(workout.progress_pct)} · PSE {formatRpe(workout.avg_rpe)} ·{" "}
                      {workout.sessions_count} {workout.sessions_count === 1 ? "sessão" : "sessões"} · última{" "}
                      {formatDay(workout.last_session_at)}
                    </span>
                  </span>
                  <ChevronRight className="h-4 w-4 shrink-0 text-[var(--app-fg-muted)]" aria-hidden="true" />
                </ProgressLink>
              </li>
            ))}
          </ul>
        </section>

        <details className={CARD}>
          <summary className="cursor-pointer px-4 py-3 text-sm font-semibold">
            Todos os exercícios ({progress.exercises.length})
          </summary>
          <ul className="divide-y divide-[var(--app-border)] border-t border-[var(--app-border)]">
            {progress.exercises.map((exercise) => (
              <li key={exercise.exercise_id}>
                <ProgressLink
                  href={progressHref(basePath, { weeks, exercicio: exercise.exercise_id })}
                  className="flex items-center justify-between gap-3 px-4 py-2.5 text-xs hover:bg-[var(--app-surface-muted)]"
                >
                  <span className="min-w-0">
                    <span className="block break-words font-medium">{exercise.name}</span>
                    <span className="block text-[11px] text-[var(--app-fg-muted)]">
                      {exercise.muscle_group ? `${exercise.muscle_group} · ` : ""}
                      <span className="font-mono tabular-nums">
                        {formatKg(exercise.first_load_kg)} → {formatKg(exercise.latest_load_kg)}
                      </span>
                    </span>
                  </span>
                  <DeltaBadge value={exercise.delta_kg} />
                </ProgressLink>
              </li>
            ))}
          </ul>
        </details>
      </div>

      <aside className="min-w-0 space-y-5 lg:col-span-4">
        <section className={`${CARD} p-5`}>
          <div className="flex items-baseline justify-between gap-2">
            <h3 className="text-sm font-semibold">Consistência (4 semanas)</h3>
            <span className="font-mono text-xs text-[var(--app-fg-muted)] tabular-nums">
              {consistency.completed_sessions} de {consistency.target_sessions}
            </span>
          </div>
          <div className="mt-4 grid grid-cols-7 gap-1.5">
            {consistency.days.map((day) => (
              <div
                key={day.date}
                // meio-dia UTC: a data já é de São Paulo e não pode voltar um dia
                title={`${formatDay(`${day.date}T12:00:00Z`)}${day.done ? " — treino concluído" : ""}`}
                className={`aspect-square rounded-[4px] ${
                  day.done ? (isCoach ? "bg-vitta-blue" : "bg-vitta-orange") : "bg-[var(--app-surface-muted)]"
                }`}
              />
            ))}
          </div>
          <p className="mt-3 text-[11px] text-[var(--app-fg-muted)]">
            Últimos 28 dias em ordem cronológica.
          </p>
        </section>

        {progress.recent_alerts.length > 0 ? (
          <section className={`${CARD} border-l-2 border-l-vitta-orange p-5`}>
            <div className="flex items-center gap-1.5 text-sm font-semibold">
              <AlertTriangle className="h-4 w-4 text-vitta-orange" />
              <h3>Alertas de dor</h3>
            </div>
            <ul className="mt-3 space-y-2.5 text-xs">
              {progress.recent_alerts.map((alert) => (
                <li key={alert.session_id} className="space-y-0.5 break-words">
                  <p className="font-medium text-[var(--app-fg)]">
                    {alert.title} ·{" "}
                    <span className="font-mono font-normal text-[var(--app-fg-muted)] tabular-nums">
                      {formatDay(alert.started_at)}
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
  );
}
