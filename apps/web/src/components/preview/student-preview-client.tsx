"use client";

import { useState } from "react";
import {
  LoadRpeChart,
  type LoadRpePoint,
} from "@/components/charts/load-rpe-chart";
import { AppTopbar, type TopbarNavItem } from "@/components/layout/app-topbar";
import type { UserPreferences } from "@/components/layout/user-menu";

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
  { id: "hoje", label: "Hoje", icon: "clipboard" },
  { id: "evolucao", label: "Evolução", icon: "trending" },
  { id: "caderno", label: "Caderno", icon: "book" },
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

  const evolution =
    EVOLUTIONS.find((item) => item.id === selectedExerciseId) ?? EVOLUTIONS[0];

  function handleSelectNav(id: string) {
    setActiveNav(id);
    const target = document.getElementById(`aluno-${id}`);
    target?.scrollIntoView({ behavior: "smooth", block: "start" });
  }

  return (
    <div className="min-h-screen bg-vitta-paper text-vitta-ink">
      <AppTopbar
        role="student"
        mode="preview"
        navItems={NAV_ITEMS}
        activeNavId={activeNav}
        onSelectNav={handleSelectNav}
        user={STUDENT_USER}
        preferences={preferences}
        onPreferencesChange={setPreferences}
      />

      <main className="mx-auto max-w-6xl space-y-10 px-4 py-10 sm:px-6 md:py-12">
        <section
          id="aluno-hoje"
          className="grid gap-6 md:grid-cols-[1.35fr_0.65fr] md:items-end"
        >
          <div className="space-y-2">
            <p className="font-mono text-xs font-medium text-vitta-ink/60">
              Segunda-feira · Inferiores A
            </p>
            <h1 className="text-balance text-3xl font-bold leading-[1.16] tracking-[-0.02em] sm:text-4xl">
              Hoje é dia de perna, Marina
            </h1>
            <p className="max-w-[60ch] text-pretty text-base leading-[1.55] text-vitta-ink/75">
              Consulte metas, cargas de referência e observações do seu coach antes de entrar na
              academia — ou acompanhe sua evolução direto pelo navegador.
            </p>
          </div>

          <div className="rounded-2xl bg-vitta-ink p-5 text-vitta-paper">
            <p className="font-mono text-xs font-medium text-vitta-volt">
              Meta da semana
            </p>
            <div className="mt-2 flex items-baseline justify-between gap-4">
              <p className="text-3xl font-semibold leading-[1.1] tracking-[-0.02em] tabular-nums">
                4 / {preferences.weeklyGoal}
              </p>
              <span className="font-mono text-xs text-vitta-mono tabular-nums">
                ~55 min estimados
              </span>
            </div>
          </div>
        </section>

        {/* Seção Sua evolução em destaque com gráfico de linha e seletor em cards horizontais sem quebra */}
        <section id="aluno-evolucao" className="space-y-4">
          <div className="flex flex-col gap-1">
            <h2 className="text-xl font-semibold leading-[1.25] tracking-[-0.015em]">
              Sua evolução
            </h2>
            <p className="text-sm text-vitta-ink/70">
              Escolha um exercício para acompanhar carga e PSE médio nas últimas 6 semanas
            </p>
          </div>

          <div
            className="flex flex-nowrap gap-3 overflow-x-auto pb-1"
            role="tablist"
            aria-label="Selecionar exercício"
          >
            {EVOLUTIONS.map((item) => {
              const active = item.id === evolution.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  role="tab"
                  aria-selected={active}
                  onClick={() => setSelectedExerciseId(item.id)}
                  className={`flex min-h-[48px] shrink-0 flex-col items-start justify-center rounded-xl border px-4 py-2.5 text-left whitespace-nowrap transition-colors focus:outline-none focus-visible:ring-2 focus-visible:ring-vitta-ink/30 ${
                    active
                      ? "border-vitta-ink bg-vitta-ink text-vitta-paper"
                      : "border-vitta-mono bg-white text-vitta-ink hover:border-vitta-ink/40"
                  }`}
                >
                  <span className="text-sm font-semibold leading-[1.25]">
                    {item.name}
                  </span>
                  <span
                    className={`mt-0.5 font-mono text-xs tabular-nums ${
                      active ? "text-vitta-volt" : "text-vitta-ink/60"
                    }`}
                  >
                    +{formatWeight(item.deltaKg, preferences.unit)} em 6 sem
                  </span>
                </button>
              );
            })}
          </div>

          <LoadRpeChart
            title={evolution.name}
            eyebrow="Progressão · 6 semanas"
            points={evolution.points}
            unit={preferences.unit}
            summaryDelta={`+${formatWeight(evolution.deltaKg, preferences.unit)} em 6 semanas`}
            comparison={`${formatWeight(evolution.beforeKg, preferences.unit)} → ${formatWeight(evolution.nowKg, preferences.unit)}`}
            footerLabel="PSE médio no período"
            footerValue={`PSE ${evolution.avgRpe}`}
          />
        </section>

        <section
          id="aluno-caderno"
          className="grid gap-6 lg:grid-cols-[1.35fr_0.65fr]"
        >
          <div className="overflow-hidden rounded-2xl border border-vitta-mono bg-white">
            <div className="flex items-center justify-between border-b border-vitta-mono px-6 py-4">
              <h2 className="text-lg font-semibold leading-[1.25] tracking-[-0.01em]">
                Plano do treino
              </h2>
              <span className="font-mono text-xs text-vitta-ink/55 tabular-nums">
                4 exercícios · 13 séries
              </span>
            </div>

            <ul className="divide-y divide-vitta-mono/50">
              {TODAY_EXERCISES.map((exercise, index) => (
                <li
                  key={exercise.id}
                  tabIndex={0}
                  onClick={() => setSelectedExerciseId(exercise.id)}
                  onKeyDown={(event) => {
                    if (event.key === "Enter" || event.key === " ") {
                      event.preventDefault();
                      setSelectedExerciseId(exercise.id);
                    }
                  }}
                  className={`flex cursor-pointer flex-col gap-3 px-6 py-5 outline-none transition-colors focus-visible:bg-vitta-paper sm:flex-row sm:items-start sm:justify-between ${
                    selectedExerciseId === exercise.id
                      ? "bg-vitta-paper/75"
                      : "hover:bg-vitta-paper/40"
                  }`}
                >
                  <div className="space-y-1">
                    <div className="flex items-center gap-2.5">
                      <span className="font-mono text-xs font-medium text-vitta-ink/50 tabular-nums">
                        {String(index + 1).padStart(2, "0")}
                      </span>
                      <h3 className="text-base font-semibold leading-[1.25] tracking-[-0.01em]">
                        {exercise.name}
                      </h3>
                    </div>
                    <p className="max-w-[52ch] pl-6 text-pretty text-sm leading-[1.5] text-vitta-ink/70">
                      {exercise.lastNote}
                    </p>
                  </div>

                  <div className="flex items-center gap-5 pl-6 font-mono text-sm tabular-nums sm:pl-0">
                    <div className="text-left sm:text-right">
                      <p className="text-xs text-vitta-ink/50">Séries</p>
                      <p className="font-semibold text-vitta-ink">{exercise.target}</p>
                    </div>
                    <div className="text-left sm:text-right">
                      <p className="text-xs text-vitta-ink/50">Meta</p>
                      <p className="font-semibold text-vitta-orange">
                        {formatWeight(exercise.loadKg, preferences.unit)}
                      </p>
                    </div>
                    <div className="text-left sm:text-right">
                      <p className="text-xs text-vitta-ink/50">PSE</p>
                      <p className="font-semibold text-vitta-ink">{exercise.rpe}</p>
                    </div>
                  </div>
                </li>
              ))}
            </ul>
          </div>

          <div className="space-y-5">
            <div className="rounded-2xl border border-vitta-mono bg-white p-6">
              <p className="font-mono text-xs font-medium text-vitta-ink/60">
                Consistência · 4 semanas
              </p>
              <p className="mt-2 text-2xl font-semibold leading-[1.2] tracking-[-0.015em]">
                Você está mais forte
              </p>
              <p className="mt-1.5 text-pretty text-sm leading-[1.5] text-vitta-ink/75">
                +{formatWeight(12.5, preferences.unit)} no Agachamento livre desde o mês passado,
                mantendo PSE médio de{" "}
                <span className="font-mono font-semibold tabular-nums">8,2</span>.
              </p>

              <div
                className="mt-5 grid grid-cols-7 gap-2"
                aria-label="Calendário de treinos das últimas 4 semanas"
              >
                {LAST_FOUR_WEEKS.map((done, i) => (
                  <div
                    key={i}
                    className={`aspect-square rounded-md ${
                      done ? "bg-vitta-orange" : "bg-vitta-mono/40"
                    }`}
                  />
                ))}
              </div>
            </div>

            <div className="rounded-2xl bg-vitta-blue p-6 text-vitta-paper">
              <p className="font-mono text-xs font-medium text-vitta-paper/80">
                Recado do coach
              </p>
              <p className="mt-2 text-pretty text-sm leading-[1.55] text-vitta-paper/95">
                “Se as duas primeiras séries do Agachamento saírem com folga, pode subir para{" "}
                {formatWeight(87.5, preferences.unit)} na terceira. Anota qualquer incômodo no
                joelho.”
              </p>
              <p className="mt-3 font-mono text-xs text-vitta-volt">
                — Coach Arthur · hoje
              </p>
            </div>
          </div>
        </section>
      </main>
    </div>
  );
}
