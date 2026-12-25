"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useEffect } from "react";
import { Dumbbell } from "lucide-react";
import { ProgressExerciseLevel } from "@/components/progress/progress-exercise";
import { ProgressOverview } from "@/components/progress/progress-overview";
import { CARD, LevelTitle, ProgressLink, Trail, pendingFocus } from "@/components/progress/progress-parts";
import { ProgressWorkoutLevel } from "@/components/progress/progress-workout";
import type { StudentProgressData } from "@/lib/progress";
import { progressHref, resolveProgressView } from "@/lib/progress-view";

type StudentProgressClientProps = {
  mode: "coach" | "student";
  progress: StudentProgressData;
  basePath: string;
};

const WEEK_OPTIONS = [4, 8, 12, 520] as const;

export function StudentProgressClient({
  mode,
  progress,
  basePath,
}: StudentProgressClientProps) {
  const searchParams = useSearchParams();
  const treino = searchParams.get("treino");
  const exercicio = searchParams.get("exercicio");
  const view = resolveProgressView(progress, { treino, exercicio });
  const isCoach = mode === "coach";
  const { weeks } = progress;
  const generalHref = progressHref(basePath, { weeks });

  useEffect(() => {
    const target = pendingFocus.current;
    pendingFocus.current = null;
    if (target === "title") {
      window.scrollTo(0, 0);
      document.getElementById("progress-title")?.focus({ preventScroll: true });
    } else if (target === "tab") {
      document.querySelector<HTMLElement>("[data-progress-tab]")?.focus();
    }
  }, [treino, exercicio]);

  const workout = view.level === "geral" ? null : view.workout;
  const trail: { label: string; href?: string }[] = [{ label: "Geral", href: generalHref }];
  if (workout) {
    trail.push({ label: workout.title, href: progressHref(basePath, { weeks, treino: workout.key }) });
  } else if (view.level === "exercicio") {
    trail.push({ label: "Todos os treinos" });
  }
  if (view.level === "exercicio") trail.push({ label: view.exercise.name });
  if (view.level === "ausente") {
    trail.push({ label: view.missing === "treino" ? "Treino" : "Exercício" });
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        {!isCoach ? (
          <div className="space-y-1">
            <h1 className="text-xl font-semibold leading-[1.25] tracking-[-0.015em]">
              Seu progresso
            </h1>
            <p className="text-xs text-[var(--app-fg-muted)]">
              Evolução de carga, esforço percebido e caderno de séries.
            </p>
          </div>
        ) : null}

        <div className="flex flex-wrap items-center gap-2">
          <div className="inline-flex items-center gap-1 rounded-md border border-[var(--app-border)] bg-[var(--app-surface)] p-0.5 text-xs">
            {WEEK_OPTIONS.map((w) => {
              const active = progress.weeks === w;
              return (
                <Link
                  key={w}
                  href={progressHref(basePath, { weeks: w, treino, exercicio })}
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
        <section className={`${CARD} px-6 py-14 text-center`}>
          <p className="text-sm font-medium text-[var(--app-fg)]">
            Nenhuma sessão concluída neste período
          </p>
          <p className="mx-auto mt-1.5 max-w-md text-xs text-[var(--app-fg-muted)]">
            Assim que {isCoach ? "o aluno sincronizar o primeiro treino" : "você sincronizar seu primeiro treino"} pelo app Android, os gráficos de Carga × PSE e o caderno aparecerão aqui.
          </p>
          {treino || exercicio ? (
            <ProgressLink href={generalHref} className="mt-3 inline-block text-xs font-medium underline">
              Voltar ao Geral
            </ProgressLink>
          ) : null}
        </section>
      ) : (
        <div className="space-y-4">
          <Trail items={trail} />
          {view.level === "geral" ? (
            <ProgressOverview progress={progress} basePath={basePath} isCoach={isCoach} />
          ) : view.level === "treino" ? (
            <ProgressWorkoutLevel key={view.workout.key} workout={view.workout} weeks={weeks} basePath={basePath} />
          ) : view.level === "exercicio" ? (
            <ProgressExerciseLevel
              progress={progress}
              workout={view.workout}
              exercise={view.exercise}
              basePath={basePath}
              isCoach={isCoach}
            />
          ) : (
            <section className={`${CARD} space-y-3 px-6 py-10 text-center`}>
              <LevelTitle>
                {view.missing === "treino"
                  ? "Este treino não tem sessões neste período."
                  : "Este exercício não tem sessões neste período."}
              </LevelTitle>
              <p className="flex flex-wrap justify-center gap-4 text-xs font-medium">
                {weeks !== 520 ? (
                  <Link href={progressHref(basePath, { weeks: 520, treino, exercicio })} className="underline">
                    Ver &quot;Tudo&quot;
                  </Link>
                ) : null}
                <ProgressLink href={generalHref} className="underline">
                  Voltar ao Geral
                </ProgressLink>
              </p>
            </section>
          )}
        </div>
      )}
    </div>
  );
}
