"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { KeyRound } from "lucide-react";
import { WorkoutBlock } from "@/components/workouts/workout-block";
import type { HydratedWorkout } from "@/lib/api/workouts";

type StudentHomeClientProps = {
  hasCoach: boolean;
  coachName: string | null;
  workouts: HydratedWorkout[];
};

export function StudentHomeClient({
  hasCoach,
  coachName,
  workouts,
}: StudentHomeClientProps) {
  const router = useRouter();
  const [code, setCode] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  async function handleRedeem(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    setSuccess(null);
    const cleaned = code.trim().toUpperCase();
    if (cleaned.length < 6) {
      setError("Digite um código de convite válido.");
      return;
    }

    setSubmitting(true);
    try {
      const res = await fetch("/api/v1/invites/redeem", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ code: cleaned }),
      });
      const json = await res.json();
      if (!res.ok || !json.ok) {
        setError(json?.error?.message ?? "Não foi possível resgatar o código.");
        return;
      }

      setCode("");
      setSuccess("Conectado ao coach com sucesso.");
      router.refresh();
    } catch {
      setError("Erro de rede ao resgatar o convite.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h1 className="text-xl font-semibold leading-[1.25] tracking-[-0.015em]">
            Hoje
          </h1>
          <p className="mt-0.5 text-xs text-[var(--app-fg-muted)]">
            {hasCoach && coachName
              ? `Acompanhado por ${coachName}`
              : "Conecte-se a um coach para receber seus treinos."}
          </p>
        </div>
      </div>

      {!hasCoach ? (
        <section className="rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
          <div className="flex items-start gap-3">
            <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-md bg-[var(--app-surface-muted)] text-vitta-blue">
              <KeyRound className="h-4 w-4" />
            </div>
            <div className="min-w-0 flex-1">
              <h2 className="text-sm font-semibold">Conectar com coach</h2>
              <p className="mt-0.5 text-xs text-[var(--app-fg-muted)]">
                Informe o código de convite de 8 caracteres enviado pelo seu coach.
              </p>

              <form
                onSubmit={handleRedeem}
                className="mt-3 flex flex-wrap items-center gap-2"
              >
                <input
                  type="text"
                  value={code}
                  onChange={(e) => setCode(e.target.value.toUpperCase())}
                  placeholder="EX: ABCD2345"
                  maxLength={12}
                  className="h-9 w-48 rounded-md border border-[var(--app-border)] bg-[var(--app-bg)] px-3 font-mono text-sm uppercase tracking-wider focus:border-vitta-blue focus:outline-none"
                />
                <button
                  type="submit"
                  disabled={submitting}
                  className="h-9 rounded-md bg-vitta-orange px-4 text-xs font-medium text-white transition-opacity hover:opacity-90 disabled:opacity-60"
                >
                  {submitting ? "Conectando..." : "Conectar"}
                </button>
              </form>

              {error ? (
                <p className="mt-2 text-xs text-red-600 dark:text-red-400">{error}</p>
              ) : null}
              {success ? (
                <p className="mt-2 text-xs text-emerald-600 dark:text-emerald-400">
                  {success}
                </p>
              ) : null}
            </div>
          </div>
        </section>
      ) : null}

      {workouts.length === 0 ? (
        <section className="rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] px-6 py-12 text-center">
          <p className="text-sm font-medium text-[var(--app-fg)]">
            Nenhum treino atribuído ainda
          </p>
          <p className="mt-1 text-xs text-[var(--app-fg-muted)]">
            {hasCoach
              ? "Assim que seu coach enviar um treino, ele aparecerá aqui."
              : "Conecte-se com seu coach acima para liberar seus treinos."}
          </p>
        </section>
      ) : (
        <div className="space-y-4">
          {workouts.map((workout, index) => (
            <WorkoutBlock key={workout.id} workout={workout} defaultOpen={index === 0} />
          ))}
        </div>
      )}
    </div>
  );
}
