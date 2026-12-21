"use client";

import { useEffect, useState } from "react";
import {
  LoadRpeChart,
  type LoadRpePoint,
} from "@/components/charts/load-rpe-chart";
import { AppTopbar, type TopbarNavItem } from "@/components/layout/app-topbar";

type UserPreferences = {
  unit: "kg" | "lb";
  weeklyGoal: number;
};

type ExerciseEvolution = {
  id: string;
  name: string;
  deltaKg: number;
  beforeKg: number;
  nowKg: number;
  avgRpe: string;
  points: LoadRpePoint[];
};

const TODAY_EXERCISES = [
  {
    id: "agachamento",
    name: "Agachamento livre",
    target: "4 × 8",
    loadKg: 85.0,
    rpe: "8",
    lastNote: "Descer controlado até paralela; subir firme.",
  },
  {
    id: "leg-press",
    name: "Leg press",
    target: "3 × 10",
    loadKg: 180.0,
    rpe: "8–9",
    lastNote: "Pés na altura média da plataforma.",
  },
  {
    id: "stiff",
    name: "Stiff",
    target: "3 × 10",
    loadKg: 62.5,
    rpe: "8",
    lastNote: "Barra rente à perna, sem perder lombar neutra.",
  },
  {
    id: "mesa-flexora",
    name: "Mesa flexora",
    target: "3 × 12",
    loadKg: 40.0,
    rpe: "9",
    lastNote: "Pausa de 1 s na contração máxima.",
  },
];

const EVOLUTIONS: ExerciseEvolution[] = [
  {
    id: "agachamento",
    name: "Agachamento livre",
    deltaKg: 12.5,
    beforeKg: 72.5,
    nowKg: 85.0,
    avgRpe: "8,2",
    points: [
      { label: "S1", loadKg: 72.5, rpe: 7.5 },
      { label: "S2", loadKg: 75.0, rpe: 7.8 },
      { label: "S3", loadKg: 77.5, rpe: 8.0 },
      { label: "S4", loadKg: 80.0, rpe: 8.2 },
      { label: "S5", loadKg: 82.5, rpe: 8.4 },
      { label: "S6", loadKg: 85.0, rpe: 8.2 },
    ],
  },
  {
    id: "leg-press",
    name: "Leg press",
    deltaKg: 20.0,
    beforeKg: 160.0,
    nowKg: 180.0,
    avgRpe: "8,5",
    points: [
      { label: "S1", loadKg: 160.0, rpe: 8.0 },
      { label: "S2", loadKg: 165.0, rpe: 8.2 },
      { label: "S3", loadKg: 170.0, rpe: 8.4 },
      { label: "S4", loadKg: 170.0, rpe: 8.1 },
      { label: "S5", loadKg: 175.0, rpe: 8.6 },
      { label: "S6", loadKg: 180.0, rpe: 8.5 },
    ],
  },
  {
    id: "stiff",
    name: "Stiff",
    deltaKg: 7.5,
    beforeKg: 55.0,
    nowKg: 62.5,
    avgRpe: "8,0",
    points: [
      { label: "S1", loadKg: 55.0, rpe: 7.4 },
      { label: "S2", loadKg: 55.0, rpe: 7.2 },
      { label: "S3", loadKg: 57.5, rpe: 7.8 },
      { label: "S4", loadKg: 60.0, rpe: 8.1 },
      { label: "S5", loadKg: 60.0, rpe: 7.9 },
      { label: "S6", loadKg: 62.5, rpe: 8.0 },
    ],
  },
  {
    id: "mesa-flexora",
    name: "Mesa flexora",
    deltaKg: 5.0,
    beforeKg: 35.0,
    nowKg: 40.0,
    avgRpe: "8,8",
    points: [
      { label: "S1", loadKg: 35.0, rpe: 8.2 },
      { label: "S2", loadKg: 35.0, rpe: 8.0 },
      { label: "S3", loadKg: 37.5, rpe: 8.6 },
      { label: "S4", loadKg: 37.5, rpe: 8.4 },
      { label: "S5", loadKg: 40.0, rpe: 9.0 },
      { label: "S6", loadKg: 40.0, rpe: 8.8 },
    ],
  },
];

const LAST_FOUR_WEEKS = [
  true, true, false, true, false, true, false,
  true, false, true, true, false, true, false,
  true, true, false, true, false, true, false,
  true, false, true, true, false, true, false,
];

const NAV_ITEMS: TopbarNavItem[] = [
  { id: "hoje", label: "Hoje" },
  { id: "evolucao", label: "Evolução" },
  { id: "caderno", label: "Caderno" },
];

const STUDENT_USER = {
  id: "preview-student",
  fullName: "Marina Souza",
  handle: "marina",
  email: "marina@vitta.app",
  avatarUrl: null,
  role: "student" as const,
};

function formatWeight(kg: number, unit: "kg" | "lb"): string {
  if (unit === "lb") {
    return `${Math.round(kg * 2.20462)} lb`;
  }
  return `${kg.toFixed(1).replace(".", ",")} kg`;
}

export function StudentPreviewClient() {
  const [activeNav, setActiveNav] = useState("hoje");
  const [selectedExerciseId, setSelectedExerciseId] = useState("agachamento");
  const [preferences, setPreferences] = useState<UserPreferences>({
    unit: "kg",
    weeklyGoal: 4,
  });

  useEffect(() => {
    try {
      const raw = window.localStorage.getItem("vitta-prefs");
      if (!raw) return;
      const parsed = JSON.parse(raw) as Partial<UserPreferences>;
      setPreferences((prev) => ({
        unit: parsed.unit === "kg" || parsed.unit === "lb" ? parsed.unit : prev.unit,
        weeklyGoal:
          typeof parsed.weeklyGoal === "number" &&
          parsed.weeklyGoal >= 1 &&
          parsed.weeklyGoal <= 7
            ? parsed.weeklyGoal
            : prev.weeklyGoal,
      }));
    } catch {
      // Ignora preferência inválida salva localmente.
    }
  }, []);

  const evolution =
    EVOLUTIONS.find((item) => item.id === selectedExerciseId) ?? EVOLUTIONS[0];

  const completedInFourWeeks = LAST_FOUR_WEEKS.filter(Boolean).length;
  const weekProgressPct = Math.min(100, Math.round((4 / preferences.weeklyGoal) * 100));

  function handleSelectNav(id: string) {
    setActiveNav(id);
    const target = document.getElementById(`aluno-${id}`);
    target?.scrollIntoView({ behavior: "smooth", block: "start" });
  }

  return (
    <div className="min-h-screen bg-[var(--app-bg)] text-[var(--app-fg)]">
      <AppTopbar
        role="student"
        mode="preview"
        navItems={NAV_ITEMS}
        activeNavId={activeNav}
        onSelectNav={handleSelectNav}
        user={STUDENT_USER}
      />

      <main className="mx-auto max-w-5xl space-y-5 px-6 py-6">
        <section
          id="aluno-hoje"
          className="flex flex-wrap items-center justify-between gap-4"
        >
          <div>
            <h1 className="text-xl font-semibold leading-[1.25] tracking-[-0.015em]">
              Inferiores A · Marina
            </h1>
            <p className="mt-0.5 text-xs text-[var(--app-fg-muted)]">
              Segunda-feira · 4 exercícios · ~55 min
            </p>
          </div>

          <div className="flex items-center gap-3">
            <span className="font-mono text-xs text-[var(--app-fg-muted)] tabular-nums">
              4/{preferences.weeklyGoal} na semana
            </span>
            <div className="h-1.5 w-20 overflow-hidden rounded-full bg-[var(--app-surface-muted)]">
              <div
                className="h-full rounded-full bg-vitta-orange"
                style={{ width: `${weekProgressPct}%` }}
              />
            </div>
          </div>
        </section>

        <div className="grid grid-cols-1 gap-5 lg:grid-cols-12">
          <div className="space-y-5 lg:col-span-8">
            <section id="aluno-evolucao">
              <LoadRpeChart
                title={evolution.name}
                points={evolution.points}
                unit={preferences.unit}
                accent="orange"
                comparison={`${formatWeight(evolution.beforeKg, preferences.unit)} → ${formatWeight(evolution.nowKg, preferences.unit)}`}
                summaryDelta={`+${formatWeight(evolution.deltaKg, preferences.unit)}`}
                footerNote={`PSE médio ${evolution.avgRpe} · 6 semanas`}
                headerTabs={EVOLUTIONS.map((item) => {
                  const active = item.id === evolution.id;
                  return (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => setSelectedExerciseId(item.id)}
                      aria-pressed={active}
                      className={`shrink-0 whitespace-nowrap rounded-md px-2.5 py-1 text-xs font-medium transition-colors ${
                        active
                          ? "bg-[var(--app-surface-muted)] text-[var(--app-fg)]"
                          : "text-[var(--app-fg-muted)] hover:text-[var(--app-fg)]"
                      }`}
                    >
                      {item.name}
                    </button>
                  );
                })}
              />
            </section>

            <section
              id="aluno-caderno"
              className="overflow-hidden rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)]"
            >
              <div className="flex items-center justify-between border-b border-[var(--app-border)] px-4 py-3">
                <h2 className="text-sm font-semibold text-[var(--app-fg)]">Plano do treino</h2>
                <span className="font-mono text-xs text-[var(--app-fg-muted)] tabular-nums">
                  13 séries
                </span>
              </div>

              <div className="overflow-x-auto">
                <table className="w-full min-w-[460px] text-left text-sm">
                  <thead>
                    <tr className="border-b border-[var(--app-border)] text-xs text-[var(--app-fg-muted)]">
                      <th className="px-4 py-2.5 font-medium">Exercício</th>
                      <th className="px-3 py-2.5 text-right font-medium">Séries</th>
                      <th className="px-3 py-2.5 text-right font-medium">Carga</th>
                      <th className="px-4 py-2.5 text-right font-medium">PSE</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-[var(--app-border)]">
                    {TODAY_EXERCISES.map((exercise) => {
                      const isSelected = selectedExerciseId === exercise.id;
                      return (
                        <tr
                          key={exercise.id}
                          tabIndex={0}
                          onClick={() => setSelectedExerciseId(exercise.id)}
                          onKeyDown={(event) => {
                            if (event.key === "Enter" || event.key === " ") {
                              event.preventDefault();
                              setSelectedExerciseId(exercise.id);
                            }
                          }}
                          className={`cursor-pointer outline-none transition-colors focus-visible:bg-[var(--app-surface-muted)] ${
                            isSelected ? "bg-[var(--app-surface-muted)]/80" : "hover:bg-[var(--app-surface-muted)]/45"
                          }`}
                        >
                          <td className="px-4 py-3">
                            <p className="font-medium text-[var(--app-fg)]">{exercise.name}</p>
                            <p className="mt-0.5 text-xs text-[var(--app-fg-muted)]">
                              {exercise.lastNote}
                            </p>
                          </td>
                          <td className="px-3 py-3 text-right font-mono text-xs text-[var(--app-fg)] tabular-nums">
                            {exercise.target}
                          </td>
                          <td className="px-3 py-3 text-right font-mono text-xs font-medium text-[var(--app-fg)] tabular-nums">
                            {formatWeight(exercise.loadKg, preferences.unit)}
                          </td>
                          <td className="px-4 py-3 text-right font-mono text-xs text-[var(--app-fg-muted)] tabular-nums">
                            {exercise.rpe}
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            </section>
          </div>

          <aside className="space-y-5 lg:col-span-4">
            <div className="rounded-xl border border-[var(--app-border)] border-l-2 border-l-vitta-blue bg-[var(--app-surface)] p-4">
              <p className="text-xs font-medium text-[var(--app-fg-muted)]">Recado do coach</p>
              <p className="mt-2 text-pretty text-sm leading-[1.5] text-[var(--app-fg)]">
                “Se as duas primeiras séries do Agachamento saírem com folga, pode subir para{" "}
                {formatWeight(87.5, preferences.unit)} na terceira. Anota qualquer incômodo no
                joelho.”
              </p>
              <p className="mt-2.5 text-xs text-[var(--app-fg-muted)]">Coach Arthur · hoje</p>
            </div>

            <div className="rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] p-4">
              <div className="flex items-center justify-between gap-2">
                <p className="text-xs font-medium text-[var(--app-fg-muted)]">Consistência</p>
                <span className="font-mono text-xs text-[var(--app-fg-muted)] tabular-nums">
                  4 semanas
                </span>
              </div>
              <p className="mt-1 text-sm font-semibold text-[var(--app-fg)] tabular-nums">
                {completedInFourWeeks} de {preferences.weeklyGoal * 4} treinos
              </p>

              <div
                className="mt-3 grid grid-cols-7 gap-1.5"
                aria-label="Calendário de treinos das últimas 4 semanas"
              >
                {LAST_FOUR_WEEKS.map((done, i) => (
                  <div
                    key={i}
                    className={`h-5 w-full rounded-[4px] ${
                      done ? "bg-vitta-orange" : "bg-[var(--app-surface-muted)]"
                    }`}
                  />
                ))}
              </div>
            </div>
          </aside>
        </div>
      </main>
    </div>
  );
}
