"use client";

import {
  CARD,
  DeltaBadge,
  LevelTitle,
  Paged,
  ProgressLink,
  SetList,
  SummaryStats,
} from "@/components/progress/progress-parts";
import { formatDay, formatKg, formatRpe } from "@/lib/format";
import type { ProgressWorkout } from "@/lib/progress";
import { buildWorkoutSessions, progressHref } from "@/lib/progress-view";

type ProgressWorkoutLevelProps = {
  workout: ProgressWorkout;
  weeks: number;
  basePath: string;
};

export function ProgressWorkoutLevel({ workout, weeks, basePath }: ProgressWorkoutLevelProps) {
  return (
    <div className="space-y-5">
      <LevelTitle>{workout.title}</LevelTitle>
      <SummaryStats summary={workout} />

      <section className="space-y-2">
        <h3 className="text-sm font-semibold">Exercícios</h3>
        <ul className={`${CARD} divide-y divide-[var(--app-border)]`}>
          {workout.exercises.map((exercise) => (
            <li key={exercise.exercise_id}>
              <ProgressLink
                href={progressHref(basePath, { weeks, treino: workout.key, exercicio: exercise.exercise_id })}
                className="flex items-center justify-between gap-3 px-4 py-2.5 text-xs hover:bg-[var(--app-surface-muted)]"
              >
                <span className="min-w-0">
                  <span className="block break-words font-medium">{exercise.name}</span>
                  <span className="block font-mono text-[11px] text-[var(--app-fg-muted)] tabular-nums">
                    {formatKg(exercise.first_load_kg)} → {formatKg(exercise.latest_load_kg)} · PSE{" "}
                    {formatRpe(exercise.avg_rpe)}
                  </span>
                </span>
                <DeltaBadge value={exercise.delta_kg} />
              </ProgressLink>
            </li>
          ))}
        </ul>
      </section>

      <section className="space-y-2">
        <h3 className="text-sm font-semibold">Sessões</h3>
        <Paged items={buildWorkoutSessions(workout)}>
          {(sessions) =>
            sessions.map((session, index) => {
              const total = session.exercises.reduce((sum, item) => sum + item.sets.length, 0);
              return (
                <details key={session.session_id} open={index === 0} className={CARD}>
                  <summary className="cursor-pointer px-4 py-3 text-xs">
                    <span className="font-mono font-medium tabular-nums">{formatDay(session.started_at)}</span>
                    <span className="text-[var(--app-fg-muted)]">
                      {" "}
                      · {total} {total === 1 ? "série" : "séries"}
                    </span>
                    {session.pain_flag ? <span className="font-medium"> · Dor relatada</span> : null}
                  </summary>
                  <div className="space-y-3 border-t border-[var(--app-border)] px-4 py-3">
                    {session.exercises.map((exercise) => (
                      <div key={exercise.exercise_id} className="space-y-1">
                        <h4 className="break-words text-xs font-semibold">{exercise.name}</h4>
                        <SetList sets={exercise.sets} />
                      </div>
                    ))}
                  </div>
                </details>
              );
            })
          }
        </Paged>
      </section>
    </div>
  );
}
