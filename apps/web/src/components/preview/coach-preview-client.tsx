"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { Plus } from "lucide-react";
import {
  LoadRpeChart,
  type LoadRpePoint,
} from "@/components/charts/load-rpe-chart";
import { AppTopbar, type TopbarNavItem } from "@/components/layout/app-topbar";

type UserPreferences = {
  unit: "kg" | "lb";
  weeklyGoal: number;
};

type StudentItem = {
  id: string;
  name: string;
  handle: string;
  lastWorkout: string;
  when: string;
  weeklyDone: number;
  weeklyGoal: number;
  avgRpe: string;
  status: "ok" | "pain" | "idle";
  alert: string;
  exercise: string;
  beforeKg: number;
  nowKg: number;
  suggestionKg: number;
  suggestionRpe: string;
  summaryDelta: string;
  series: LoadRpePoint[];
};

const STUDENTS: StudentItem[] = [
  {
    id: "marina",
    name: "Marina Souza",
    handle: "@marina",
    lastWorkout: "Inferiores A",
    when: "Hoje · 07:40",
    weeklyDone: 4,
    weeklyGoal: 4,
    avgRpe: "8,2",
    status: "ok",
    alert: "Pronta para subir +2,5 kg",
    exercise: "Agachamento livre",
    beforeKg: 72.5,
    nowKg: 85.0,
    suggestionKg: 87.5,
    suggestionRpe: "PSE 8–9",
    summaryDelta: "+12,5 kg",
    series: [
      { label: "S1", loadKg: 72.5, rpe: 7.5 },
      { label: "S2", loadKg: 75.0, rpe: 7.8 },
      { label: "S3", loadKg: 77.5, rpe: 8.0 },
      { label: "S4", loadKg: 80.0, rpe: 8.2 },
      { label: "S5", loadKg: 82.5, rpe: 8.4 },
      { label: "S6", loadKg: 85.0, rpe: 8.2 },
    ],
  },
  {
    id: "lucas",
    name: "Lucas Andrade",
    handle: "@lucas",
    lastWorkout: "Superiores B",
    when: "Ontem · 19:15",
    weeklyDone: 3,
    weeklyGoal: 4,
    avgRpe: "8,9",
    status: "pain",
    alert: "Dor leve no ombro direito",
    exercise: "Supino reto",
    beforeKg: 70.0,
    nowKg: 70.0,
    suggestionKg: 70.0,
    suggestionRpe: "PSE 7–8",
    summaryDelta: "0,0 kg",
    series: [
      { label: "S1", loadKg: 70.0, rpe: 7.6 },
      { label: "S2", loadKg: 72.5, rpe: 8.1 },
      { label: "S3", loadKg: 75.0, rpe: 8.6 },
      { label: "S4", loadKg: 75.0, rpe: 8.8 },
      { label: "S5", loadKg: 72.5, rpe: 9.0 },
      { label: "S6", loadKg: 70.0, rpe: 8.9 },
    ],
  },
  {
    id: "camila",
    name: "Camila Rocha",
    handle: "@camila",
    lastWorkout: "Costas e bíceps",
    when: "Há 3 dias",
    weeklyDone: 2,
    weeklyGoal: 4,
    avgRpe: "7,4",
    status: "idle",
    alert: "Sem registro há 3 dias",
    exercise: "Puxada frente",
    beforeKg: 40.0,
    nowKg: 45.0,
    suggestionKg: 47.5,
    suggestionRpe: "PSE 8",
    summaryDelta: "+5,0 kg",
    series: [
      { label: "S1", loadKg: 40.0, rpe: 7.2 },
      { label: "S2", loadKg: 42.5, rpe: 7.4 },
      { label: "S3", loadKg: 42.5, rpe: 7.1 },
      { label: "S4", loadKg: 45.0, rpe: 7.5 },
      { label: "S5", loadKg: 45.0, rpe: 7.3 },
      { label: "S6", loadKg: 45.0, rpe: 7.4 },
    ],
  },
  {
    id: "pedro",
    name: "Pedro Lima",
    handle: "@pedro",
    lastWorkout: "Inferiores B",
    when: "Hoje · 12:10",
    weeklyDone: 5,
    weeklyGoal: 5,
    avgRpe: "8,0",
    status: "ok",
    alert: "4 semanas consistentes",
    exercise: "Levantamento terra",
    beforeKg: 115.0,
    nowKg: 130.0,
    suggestionKg: 135.0,
    suggestionRpe: "PSE 8",
    summaryDelta: "+15,0 kg",
    series: [
      { label: "S1", loadKg: 115.0, rpe: 7.5 },
      { label: "S2", loadKg: 120.0, rpe: 7.8 },
      { label: "S3", loadKg: 122.5, rpe: 7.9 },
      { label: "S4", loadKg: 125.0, rpe: 8.1 },
      { label: "S5", loadKg: 127.5, rpe: 8.0 },
      { label: "S6", loadKg: 130.0, rpe: 8.0 },
    ],
  },
];

const NAV_ITEMS: TopbarNavItem[] = [
  { id: "turma", label: "Turma" },
  { id: "treinos", label: "Treinos" },
  { id: "biblioteca", label: "Biblioteca" },
];

const COACH_USER = {
  id: "preview-coach",
  fullName: "Arthur Marinho",
  handle: "arthur_coach",
  email: "arthur@vitta.app",
  avatarUrl: null,
  role: "coach" as const,
};

function formatWeight(kg: number, unit: "kg" | "lb"): string {
  if (unit === "lb") {
    return `${Math.round(kg * 2.20462)} lb`;
  }
  return `${kg.toFixed(1).replace(".", ",")} kg`;
}

export function CoachPreviewClient() {
  const [activeNav, setActiveNav] = useState("turma");
  const [selectedId, setSelectedId] = useState("marina");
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

  const selected =
    STUDENTS.find((student) => student.id === selectedId) ?? STUDENTS[0];

  function handleSelectNav(id: string) {
    setActiveNav(id);
    const target = document.getElementById(`coach-${id}`);
    target?.scrollIntoView({ behavior: "smooth", block: "start" });
  }

  return (
    <div className="min-h-screen bg-[var(--app-bg)] text-[var(--app-fg)]">
      <AppTopbar
        role="coach"
        mode="preview"
        navItems={NAV_ITEMS}
        activeNavId={activeNav}
        onSelectNav={handleSelectNav}
        user={COACH_USER}
      />

      <main className="mx-auto max-w-5xl space-y-5 px-6 py-6">
        <section
          id="coach-turma"
          className="flex flex-wrap items-center justify-between gap-4"
        >
          <div>
            <h1 className="text-xl font-semibold leading-[1.25] tracking-[-0.015em]">
              Sua turma
            </h1>
            <p className="mt-0.5 text-xs text-[var(--app-fg-muted)] tabular-nums">
              12 alunos ativos · 2 alertas
            </p>
          </div>

          <Link
            href="/cadastro"
            className="inline-flex h-8 items-center gap-1.5 whitespace-nowrap rounded-lg bg-[var(--app-fg)] px-3 text-xs font-medium text-[var(--app-bg)] transition-opacity hover:opacity-90"
          >
            <Plus size={14} strokeWidth={1.75} />
            Novo treino
          </Link>
        </section>

        <section className="grid grid-cols-3 divide-x divide-[var(--app-border)] rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)]">
          <div className="px-5 py-3.5">
            <p className="text-xs text-[var(--app-fg-muted)]">Alunos ativos</p>
            <p className="mt-1 text-xl font-semibold leading-[1.1] tracking-[-0.02em] tabular-nums">
              12
            </p>
          </div>
          <div className="px-5 py-3.5">
            <p className="text-xs text-[var(--app-fg-muted)]">Treinos hoje</p>
            <p className="mt-1 text-xl font-semibold leading-[1.1] tracking-[-0.02em] tabular-nums">
              2 / 4
            </p>
          </div>
          <div className="px-5 py-3.5">
            <p className="text-xs text-[var(--app-fg-muted)]">Alertas abertos</p>
            <p className="mt-1 text-xl font-semibold leading-[1.1] tracking-[-0.02em] text-vitta-orange tabular-nums">
              2
            </p>
          </div>
        </section>

        <section
          id="coach-treinos"
          className="grid grid-cols-1 gap-5 lg:grid-cols-12"
        >
          <div className="overflow-hidden rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] lg:col-span-7">
            <div className="flex items-center justify-between border-b border-[var(--app-border)] px-4 py-3">
              <h2 className="text-sm font-semibold text-[var(--app-fg)]">
                Acompanhamento recente
              </h2>
              <span className="font-mono text-xs text-[var(--app-fg-muted)]">
                4 em destaque
              </span>
            </div>

            <div className="overflow-x-auto">
              <table className="w-full min-w-[460px] text-left text-sm">
                <thead>
                  <tr className="border-b border-[var(--app-border)] text-xs text-[var(--app-fg-muted)]">
                    <th className="px-4 py-2.5 font-medium">Aluno</th>
                    <th className="px-3 py-2.5 font-medium">Treino</th>
                    <th className="px-3 py-2.5 text-right font-medium">Meta</th>
                    <th className="px-4 py-2.5 font-medium">Sinal</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[var(--app-border)]">
                  {STUDENTS.map((student) => {
                    const isSelected = student.id === selected.id;
                    const dotColor =
                      student.status === "pain"
                        ? "bg-vitta-orange"
                        : student.status === "idle"
                          ? "bg-[var(--app-fg-muted)]"
                          : "bg-emerald-600";
                    const statusLabel =
                      student.status === "pain"
                        ? "Dor"
                        : student.status === "idle"
                          ? "Parado"
                          : "Em dia";

                    return (
                      <tr
                        key={student.id}
                        tabIndex={0}
                        aria-selected={isSelected}
                        onClick={() => setSelectedId(student.id)}
                        onKeyDown={(event) => {
                          if (event.key === "Enter" || event.key === " ") {
                            event.preventDefault();
                            setSelectedId(student.id);
                          }
                        }}
                        className={`cursor-pointer outline-none transition-colors focus-visible:bg-[var(--app-surface-muted)] ${
                          isSelected ? "bg-[var(--app-surface-muted)]/90" : "hover:bg-[var(--app-surface-muted)]/45"
                        }`}
                      >
                        <td className="px-4 py-3">
                          <p className="font-medium text-[var(--app-fg)]">{student.name}</p>
                          <p className="font-mono text-xs text-[var(--app-fg-muted)]">
                            {student.handle}
                          </p>
                        </td>
                        <td className="px-3 py-3">
                          <p className="text-xs font-medium text-[var(--app-fg)]">
                            {student.lastWorkout}
                          </p>
                          <p className="font-mono text-[11px] text-[var(--app-fg-muted)] tabular-nums">
                            {student.when}
                          </p>
                        </td>
                        <td className="px-3 py-3 text-right font-mono text-xs text-[var(--app-fg)] tabular-nums">
                          {student.weeklyDone}/{student.weeklyGoal}
                        </td>
                        <td className="px-4 py-3">
                          <span className="inline-flex items-center gap-1.5 text-xs font-medium text-[var(--app-fg)]">
                            <span
                              className={`h-2 w-2 rounded-full ${dotColor}`}
                              aria-hidden="true"
                            />
                            {statusLabel}
                          </span>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          </div>

          <div className="lg:col-span-5">
            <LoadRpeChart
              title={`${selected.exercise} · ${selected.name.split(" ")[0]}`}
              points={selected.series}
              unit={preferences.unit}
              accent="blue"
              comparison={`${formatWeight(selected.beforeKg, preferences.unit)} → ${formatWeight(selected.nowKg, preferences.unit)}`}
              summaryDelta={selected.summaryDelta}
              footerNote={`Sugestão: ${formatWeight(selected.suggestionKg, preferences.unit)} · ${selected.suggestionRpe}`}
            />
          </div>
        </section>

        <section
          id="coach-biblioteca"
          className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] px-5 py-4"
        >
          <div>
            <h2 className="text-sm font-semibold text-[var(--app-fg)]">Biblioteca base</h2>
            <p className="mt-0.5 text-xs text-[var(--app-fg-muted)]">
              24 exercícios globais prontos para montar treinos na Fase 1
            </p>
          </div>
          <span className="font-mono text-xs text-[var(--app-fg-muted)] tabular-nums">
            6 grupos musculares
          </span>
        </section>
      </main>
    </div>
  );
}
