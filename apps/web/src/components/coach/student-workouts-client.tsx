"use client";

import Link from "next/link";
import { useState } from "react";
import { CopyPlus, Plus } from "lucide-react";
import { CoachWorkoutBlocks } from "@/components/coach/coach-workout-blocks";
import type { HydratedWorkout } from "@/lib/api/workouts";

type StudentWorkoutsClientProps = {
  studentId: string;
  active: boolean;
  initialWorkouts: HydratedWorkout[];
};

export function StudentWorkoutsClient({ studentId, active, initialWorkouts }: StudentWorkoutsClientProps) {
  const [workouts, setWorkouts] = useState(initialWorkouts);

  return (
    <div className="space-y-4">
      {active ? (
        <div className="flex flex-wrap justify-end gap-2">
          <Link
            href={`/app/treinos?aba=biblioteca&aluno=${studentId}`}
            className="inline-flex h-8 items-center gap-1.5 rounded-md border border-[var(--app-border)] bg-[var(--app-surface)] px-3 text-xs font-medium transition-colors hover:bg-[var(--app-surface-muted)]"
          >
            <CopyPlus className="h-3.5 w-3.5" />
            Enviar da biblioteca
          </Link>
          <Link
            href={`/app/treinos/novo?student=${studentId}`}
            className="inline-flex h-8 items-center gap-1.5 rounded-md bg-vitta-blue px-3 text-xs font-medium text-white transition-opacity hover:opacity-90"
          >
            <Plus className="h-3.5 w-3.5" />
            Montar treino
          </Link>
        </div>
      ) : null}

      {workouts.length === 0 ? (
        <p className="rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] px-6 py-12 text-center text-sm text-[var(--app-fg-muted)]">
          Você ainda não enviou treinos para este aluno.
        </p>
      ) : null}

      <CoachWorkoutBlocks
        workouts={workouts}
        archived={!active}
        openId={initialWorkouts[0]?.id}
        onChange={(workout) => setWorkouts((prev) => prev.map((w) => (w.id === workout.id ? workout : w)))}
        onCreated={() => {}}
        onRemoved={(id) => setWorkouts((prev) => prev.filter((w) => w.id !== id))}
      />
    </div>
  );
}
