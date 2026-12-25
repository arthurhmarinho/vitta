"use client";

import { LoadRpeChart } from "@/components/charts/load-rpe-chart";
import {
  CARD,
  LevelTitle,
  Paged,
  ProgressLink,
  SetList,
} from "@/components/progress/progress-parts";
import { formatDay, formatDeltaKg, formatKg, formatRpe } from "@/lib/format";
import type { ProgressExercise, ProgressWorkout, StudentProgressData } from "@/lib/progress";
import { firstSetChange, progressHref } from "@/lib/progress-view";

type ProgressExerciseLevelProps = {
  progress: StudentProgressData;
  workout: ProgressWorkout | null;
  exercise: ProgressExercise;
  basePath: string;
  isCoach: boolean;
};

export function ProgressExerciseLevel({
  progress,
  workout,
  exercise,
  basePath,
  isCoach,
}: ProgressExerciseLevelProps) {
  const { weeks } = progress;
  const firstSet = firstSetChange(exercise);
  const inOtherWorkouts =
    workout !== null &&
    progress.workouts.some(
      (item) => item.key !== workout.key && item.exercises.some((e) => e.exercise_id === exercise.exercise_id)
    );
  const viewKey = `${workout?.key ?? ""}|${exercise.exercise_id}`;

  return (
    <div className="space-y-5">
      <div className="space-y-1">
        <LevelTitle>{exercise.name}</LevelTitle>
        <p className="break-words text-xs text-[var(--app-fg-muted)]">
          {[exercise.muscle_group, workout?.title ?? "Todos os treinos"].filter(Boolean).join(" · ")}
        </p>
      </div>

      <div className="space-y-1 font-mono text-xs tabular-nums">
        <p>
          Carga máxima: {formatKg(exercise.first_load_kg)} → {formatKg(exercise.latest_load_kg)} (
          {formatDeltaKg(exercise.delta_kg)})
        </p>
        {firstSet ? (
          <p>
            1ª série: {formatKg(firstSet.first)} → {formatKg(firstSet.latest)}
          </p>
        ) : null}
      </div>

      <LoadRpeChart
        key={viewKey}
        title={exercise.name}
        points={exercise.series.map((point) => ({
          label: formatDay(point.started_at),
          loadKg: point.max_load_kg,
          rpe: point.avg_rpe,
        }))}
        accent={isCoach ? "blue" : "orange"}
        summaryDelta={formatDeltaKg(exercise.delta_kg)}
        summaryDeltaValue={exercise.delta_kg}
        footerNote={
          isCoach && exercise.suggested_next_load_kg !== null
            ? `Sugestão: ${formatKg(exercise.suggested_next_load_kg)} — ${exercise.suggestion_reason ?? ""}`
            : undefined
        }
        headerTabs={workout?.exercises.map((item) => {
          const active = item.exercise_id === exercise.exercise_id;
          return (
            <ProgressLink
              key={item.exercise_id}
              focus="tab"
              href={progressHref(basePath, { weeks, treino: workout.key, exercicio: item.exercise_id })}
              aria-current={active ? "true" : undefined}
              data-progress-tab={active || undefined}
              className={`shrink-0 whitespace-nowrap rounded-md px-2.5 py-1 text-xs font-medium transition-colors ${
                active
                  ? "bg-[var(--app-surface-muted)] text-[var(--app-fg)]"
                  : "text-[var(--app-fg-muted)] hover:text-[var(--app-fg)]"
              }`}
            >
              {item.name}
            </ProgressLink>
          );
        })}
      />

      {inOtherWorkouts ? (
        <ProgressLink
          href={progressHref(basePath, { weeks, exercicio: exercise.exercise_id })}
          className="inline-block text-xs font-medium underline underline-offset-2"
        >
          Ver este exercício em todos os treinos
        </ProgressLink>
      ) : null}

      <section className="space-y-2">
        <h3 className="text-sm font-semibold">Série a série</h3>
        <Paged key={viewKey} items={[...exercise.series].reverse()}>
          {(points) =>
            points.map((point) => (
              <article key={point.session_id} className={`${CARD} space-y-2 px-4 py-3`}>
                <h4 className="font-mono text-xs tabular-nums">
                  <span className="font-semibold">{formatDay(point.started_at)}</span>
                  <span className="text-[var(--app-fg-muted)]">
                    {" "}
                    · máx. {formatKg(point.max_load_kg)} · PSE médio {formatRpe(point.avg_rpe)}
                  </span>
                </h4>
                <SetList sets={point.sets} />
              </article>
            ))
          }
        </Paged>
      </section>
    </div>
  );
}
