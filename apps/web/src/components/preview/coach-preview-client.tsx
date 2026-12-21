"use client";

import { useState } from "react";
import Link from "next/link";
import { Plus } from "lucide-react";
import {
  LoadRpeChart,
  type LoadRpePoint,
} from "@/components/charts/load-rpe-chart";
import { AppTopbar, type TopbarNavItem } from "@/components/layout/app-topbar";
import type { UserPreferences } from "@/components/layout/user-menu";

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
    alert: "Pronta para subir +2,5 kg no Agachamento",
    exercise: "Agachamento livre",
    suggestionKg: 87.5,
    suggestionRpe: "PSE 8–9",
    summaryDelta: "+12,5 kg em 6 sem",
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
    alert: "Dor leve no ombro direito no Supino reto",
    exercise: "Supino reto",
    suggestionKg: 70.0,
    suggestionRpe: "PSE 7–8",
    summaryDelta: "Manter carga",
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
    alert: "Sem treino registrado nos últimos 3 dias",
    exercise: "Puxada frente",
    suggestionKg: 47.5,
    suggestionRpe: "PSE 8",
    summaryDelta: "+5,0 kg em 6 sem",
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
    alert: "Constância de 4 semanas seguidas",
    exercise: "Levantamento terra",
    suggestionKg: 135.0,
    suggestionRpe: "PSE 8",
    summaryDelta: "+15,0 kg em 6 sem",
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
  { id: "turma", label: "Turma", icon: "users" },
  { id: "treinos", label: "Treinos", icon: "dumbbell" },
  { id: "biblioteca", label: "Biblioteca", icon: "library" },
];

const COACH_USER = {
  id: "preview-coach",
  fullName: "Arthur Marinho",
  handle: "arthur_coach",
  email: "arthur@vitta.app",
  avatarUrl: null,
  role: "coach" as const,
};

function formatSuggestion(kg: number, unit: "kg" | "lb"): string {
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

  const selected =
    STUDENTS.find((student) => student.id === selectedId) ?? STUDENTS[0];

  function handleSelectNav(id: string) {
    setActiveNav(id);
    const target = document.getElementById(`coach-${id}`);
    target?.scrollIntoView({ behavior: "smooth", block: "start" });
  }

  return (
    <div className="min-h-screen bg-vitta-paper text-vitta-ink">
      <AppTopbar
        role="coach"
        mode="preview"
        navItems={NAV_ITEMS}
        activeNavId={activeNav}
        onSelectNav={handleSelectNav}
        user={COACH_USER}
        preferences={preferences}
        onPreferencesChange={setPreferences}
      />

      <main className="mx-auto max-w-6xl space-y-10 px-4 py-10 sm:px-6 md:py-12">
        <section
          id="coach-turma"
          className="flex flex-col justify-between gap-6 md:flex-row md:items-end"
        >
          <div className="space-y-2">
            <p className="font-mono text-xs font-medium text-vitta-ink/60">
              Painel do coach
            </p>
            <h1 className="text-balance text-3xl font-bold leading-[1.16] tracking-[-0.02em] sm:text-4xl">
              Sua turma hoje
            </h1>
            <p className="max-w-[62ch] text-pretty text-base leading-[1.55] text-vitta-ink/75">
              Visão rápida de quem treinou, alertas de dor e oportunidades de progressão com base
              nas últimas sessões registradas.
            </p>
          </div>

          <Link
            href="/cadastro"
            className="inline-flex items-center gap-2 whitespace-nowrap rounded-xl bg-vitta-blue px-4 py-2.5 text-sm font-medium text-vitta-paper transition-opacity hover:opacity-90"
          >
            <Plus size={16} strokeWidth={1.5} />
            Novo treino
          </Link>
        </section>

        <section className="grid gap-4 sm:grid-cols-3">
          <div className="rounded-2xl border border-vitta-mono bg-white p-6">
            <p className="text-xs font-medium text-vitta-ink/60">Alunos ativos</p>
            <p className="mt-2 text-3xl font-semibold leading-[1.1] tracking-[-0.02em] tabular-nums">
              12
            </p>
            <p className="mt-1.5 text-sm leading-[1.5] text-vitta-ink/70">
              10 bateram a meta da semana passada
            </p>
          </div>

          <div className="rounded-2xl border border-vitta-mono bg-white p-6">
            <p className="text-xs font-medium text-vitta-ink/60">Treinos hoje</p>
            <p className="mt-2 text-3xl font-semibold leading-[1.1] tracking-[-0.02em] tabular-nums">
              2 / 4
            </p>
            <p className="mt-1.5 text-sm leading-[1.5] text-vitta-ink/70">
              Última sessão enviada às <span className="font-mono tabular-nums">12:10</span>
            </p>
          </div>

          <div className="rounded-2xl bg-vitta-volt p-6 text-vitta-ink">
            <p className="text-xs font-medium text-vitta-ink/75">Alertas abertos</p>
            <p className="mt-2 text-3xl font-semibold leading-[1.1] tracking-[-0.02em] tabular-nums">
              2
            </p>
            <p className="mt-1.5 text-sm leading-[1.5] text-vitta-ink/80">
              1 alerta de dor · 1 sugestão de carga
            </p>
          </div>
        </section>

        <section
          id="coach-treinos"
          className="grid gap-6 lg:grid-cols-[1.3fr_0.7fr]"
        >
          <div className="overflow-hidden rounded-2xl border border-vitta-mono bg-white">
            <div className="flex items-center justify-between border-b border-vitta-mono px-6 py-4">
              <h2 className="text-lg font-semibold leading-[1.25] tracking-[-0.01em]">
                Acompanhamento recente
              </h2>
              <span className="font-mono text-xs text-vitta-ink/55 tabular-nums">
                Clique para ver o gráfico
              </span>
            </div>

            <div className="overflow-x-auto">
              <table className="w-full min-w-[560px] text-left text-sm">
                <thead>
                  <tr className="border-b border-vitta-mono/70 text-xs font-medium text-vitta-ink/60">
                    <th className="px-6 py-3 font-medium">Aluno</th>
                    <th className="px-4 py-3 font-medium">Último treino</th>
                    <th className="px-4 py-3 text-right font-medium">Meta</th>
                    <th className="px-4 py-3 text-right font-medium">PSE médio</th>
                    <th className="px-6 py-3 font-medium">Sinal</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-vitta-mono/50">
                  {STUDENTS.map((student) => {
                    const isSelected = student.id === selected.id;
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
                        className={`cursor-pointer align-top outline-none transition-colors focus-visible:bg-vitta-paper ${
                          isSelected
                            ? "bg-vitta-paper/90"
                            : "hover:bg-vitta-paper/45"
                        }`}
                      >
                        <td className="px-6 py-4">
                          <div className="flex items-center gap-2">
                            <span
                              className={`h-2 w-2 rounded-full ${
                                isSelected ? "bg-vitta-blue" : "bg-transparent"
                              }`}
                              aria-hidden="true"
                            />
                            <div>
                              <p className="font-semibold text-vitta-ink">{student.name}</p>
                              <p className="font-mono text-xs text-vitta-ink/55">
                                {student.handle}
                              </p>
                            </div>
                          </div>
                        </td>
                        <td className="px-4 py-4">
                          <p className="font-medium text-vitta-ink">{student.lastWorkout}</p>
                          <p className="font-mono text-xs text-vitta-ink/55 tabular-nums">
                            {student.when}
                          </p>
                        </td>
                        <td className="px-4 py-4 text-right font-mono font-medium tabular-nums">
                          {student.weeklyDone}/{student.weeklyGoal}
                        </td>
                        <td className="px-4 py-4 text-right font-mono font-medium tabular-nums">
                          {student.avgRpe}
                        </td>
                        <td className="px-6 py-4">
                          <span
                            className={`inline-block whitespace-nowrap rounded-lg px-2 py-0.5 font-mono text-xs font-medium ${
                              student.status === "pain"
                                ? "bg-vitta-orange/15 text-vitta-ink"
                                : student.status === "idle"
                                  ? "bg-vitta-mono/40 text-vitta-ink/80"
                                  : "bg-vitta-volt/70 text-vitta-ink"
                            }`}
                          >
                            {student.status === "pain"
                              ? "Dor"
                              : student.status === "idle"
                                ? "Parado"
                                : "Em dia"}
                          </span>
                          <p className="mt-1.5 max-w-[26ch] text-pretty text-xs leading-[1.45] text-vitta-ink/70">
                            {student.alert}
                          </p>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          </div>

          <LoadRpeChart
            title={`${selected.exercise} — ${selected.name.split(" ")[0]}`}
            subtitle={selected.alert}
            points={selected.series}
            unit={preferences.unit}
            summaryDelta={selected.summaryDelta}
            footerLabel="Sugestão para próxima sessão"
            footerValue={`${formatSuggestion(selected.suggestionKg, preferences.unit)} · ${selected.suggestionRpe}`}
          />
        </section>

        <section
          id="coach-biblioteca"
          className="rounded-2xl border border-vitta-mono bg-white p-6"
        >
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <h2 className="text-lg font-semibold leading-[1.25] tracking-[-0.01em]">
                Biblioteca base
              </h2>
              <p className="mt-1 text-sm text-vitta-ink/70">
                24 exercícios globais prontos para montar treinos na Fase 1
              </p>
            </div>
            <span className="font-mono text-xs text-vitta-ink/55 tabular-nums">
              6 grupos musculares
            </span>
          </div>
        </section>
      </main>
    </div>
  );
}
