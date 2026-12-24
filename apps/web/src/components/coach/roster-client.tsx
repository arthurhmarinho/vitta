"use client";

import Link from "next/link";
import { useState } from "react";
import {
  Archive,
  BarChart3,
  Dumbbell,
  ListChecks,
  Pencil,
  Plus,
  RotateCcw,
  UserPlus,
  X,
} from "lucide-react";
import { InvitesDrawer } from "@/components/coach/invites-drawer";
import type { StudentAlertStatus } from "@/lib/roster-status";
import type { CoachInviteRow, CoachStudentStatus } from "@/lib/supabase/types";

export type RosterStudent = {
  link_id: string;
  student_id: string;
  status: CoachStudentStatus;
  weekly_goal: number;
  notes: string | null;
  created_at: string;
  profile: {
    id: string;
    full_name: string;
    handle: string | null;
    avatar_url: string | null;
  };
  active_workouts_count: number;
  sessions_this_week: number;
  last_session_at: string | null;
  latest_pain_note: string | null;
  alert_status: StudentAlertStatus;
};

function signalBadge(student: RosterStudent): {
  label: string;
  className: string;
} {
  if (student.alert_status === "pain") {
    return {
      label: student.latest_pain_note ?? "Dor reportada",
      className: "bg-vitta-volt text-vitta-ink",
    };
  }
  if (student.alert_status === "idle") {
    return {
      label: "Parado",
      className: "bg-vitta-orange text-vitta-ink",
    };
  }
  return {
    label: "Em dia",
    className: "bg-[var(--app-surface-muted)] text-[var(--app-fg-muted)]",
  };
}

type RosterClientProps = {
  initialStudents: RosterStudent[];
  initialInvites: CoachInviteRow[];
};

function initialsFromName(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return "A";
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

export function RosterClient({
  initialStudents,
  initialInvites,
}: RosterClientProps) {
  const [students, setStudents] = useState<RosterStudent[]>(initialStudents);
  const [invites, setInvites] = useState<CoachInviteRow[]>(initialInvites);
  const [statusFilter, setStatusFilter] = useState<"active" | "archived">("active");
  const [invitesOpen, setInvitesOpen] = useState(false);
  const [editing, setEditing] = useState<RosterStudent | null>(null);
  const [editGoal, setEditGoal] = useState(4);
  const [editNotes, setEditNotes] = useState("");
  const [saving, setSaving] = useState(false);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const visibleStudents = students.filter((s) => s.status === statusFilter);
  const activeCount = students.filter((s) => s.status === "active").length;
  const assignedWorkoutsCount = students
    .filter((s) => s.status === "active")
    .reduce((acc, s) => acc + s.active_workouts_count, 0);
  const activeInvitesCount = invites.filter(
    (inv) =>
      new Date(inv.expires_at).getTime() > Date.now() &&
      inv.uses_count < inv.max_uses
  ).length;

  function openEdit(student: RosterStudent) {
    setError(null);
    setEditing(student);
    setEditGoal(student.weekly_goal);
    setEditNotes(student.notes ?? "");
  }

  async function handleSaveEdit(e: React.FormEvent) {
    e.preventDefault();
    if (!editing) return;
    setError(null);
    setSaving(true);

    try {
      const res = await fetch(`/api/v1/students/${editing.student_id}`, {
        method: "PATCH",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          weekly_goal: Number(editGoal),
          notes: editNotes.trim() ? editNotes.trim() : null,
        }),
      });
      const json = await res.json();
      if (!res.ok || !json.ok) {
        setError(json?.error?.message ?? "Não foi possível salvar as alterações.");
        return;
      }

      setStudents((prev) =>
        prev.map((item) =>
          item.student_id === editing.student_id
            ? {
                ...item,
                weekly_goal: json.data.student.weekly_goal,
                notes: json.data.student.notes,
              }
            : item
        )
      );
      setEditing(null);
    } catch {
      setError("Erro de rede ao salvar aluno.");
    } finally {
      setSaving(false);
    }
  }

  async function handleToggleStatus(student: RosterStudent) {
    setError(null);
    setBusyId(student.student_id);
    const nextStatus: CoachStudentStatus =
      student.status === "active" ? "archived" : "active";

    try {
      const res = await fetch(`/api/v1/students/${student.student_id}`, {
        method: "PATCH",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ status: nextStatus }),
      });
      const json = await res.json();
      if (!res.ok || !json.ok) {
        setError(json?.error?.message ?? "Não foi possível atualizar o status.");
        return;
      }

      setStudents((prev) =>
        prev.map((item) =>
          item.student_id === student.student_id
            ? { ...item, status: nextStatus }
            : item
        )
      );
    } catch {
      setError("Erro de rede ao atualizar status.");
    } finally {
      setBusyId(null);
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold leading-[1.25] tracking-[-0.015em]">
            Turma
          </h1>
          <p className="mt-0.5 text-xs text-[var(--app-fg-muted)]">
            Acompanhe alunos vinculados, metas semanais e treinos ativos.
          </p>
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => setInvitesOpen(true)}
            className="inline-flex h-8 items-center gap-1.5 rounded-md border border-[var(--app-border)] bg-[var(--app-surface)] px-3 text-xs font-medium text-[var(--app-fg)] transition-colors hover:bg-[var(--app-surface-muted)]"
          >
            <UserPlus className="h-3.5 w-3.5" />
            Convidar aluno
          </button>
          <Link
            href="/app/treinos/novo"
            className="inline-flex h-8 items-center gap-1.5 rounded-md bg-vitta-blue px-3 text-xs font-medium text-white transition-opacity hover:opacity-90"
          >
            <Plus className="h-3.5 w-3.5" />
            Novo treino
          </Link>
        </div>
      </div>

      <section className="grid grid-cols-3 divide-x divide-[var(--app-border)] rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)]">
        <div className="px-4 py-3.5">
          <p className="text-xs text-[var(--app-fg-muted)]">Alunos ativos</p>
          <p className="mt-1 font-mono text-lg font-semibold tabular-nums">
            {activeCount}
          </p>
        </div>
        <div className="px-4 py-3.5">
          <p className="text-xs text-[var(--app-fg-muted)]">Treinos enviados</p>
          <p className="mt-1 font-mono text-lg font-semibold tabular-nums">
            {assignedWorkoutsCount}
          </p>
        </div>
        <div className="px-4 py-3.5">
          <p className="text-xs text-[var(--app-fg-muted)]">Convites ativos</p>
          <p className="mt-1 font-mono text-lg font-semibold tabular-nums">
            {activeInvitesCount}
          </p>
        </div>
      </section>

      {error ? (
        <p className="rounded-lg border border-red-500/20 bg-red-500/10 px-3 py-2 text-xs text-red-600 dark:text-red-400">
          {error}
        </p>
      ) : null}

      <section className="rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)]">
        <div className="flex items-center justify-between border-b border-[var(--app-border)] px-4 py-2.5">
          <div className="inline-flex items-center gap-1 rounded-md bg-[var(--app-surface-muted)] p-0.5 text-xs">
            <button
              type="button"
              onClick={() => setStatusFilter("active")}
              className={`rounded px-2.5 py-1 font-medium transition-colors ${
                statusFilter === "active"
                  ? "bg-[var(--app-surface)] text-[var(--app-fg)] shadow-sm"
                  : "text-[var(--app-fg-muted)] hover:text-[var(--app-fg)]"
              }`}
            >
              Ativos ({activeCount})
            </button>
            <button
              type="button"
              onClick={() => setStatusFilter("archived")}
              className={`rounded px-2.5 py-1 font-medium transition-colors ${
                statusFilter === "archived"
                  ? "bg-[var(--app-surface)] text-[var(--app-fg)] shadow-sm"
                  : "text-[var(--app-fg-muted)] hover:text-[var(--app-fg)]"
              }`}
            >
              Arquivados ({students.length - activeCount})
            </button>
          </div>
        </div>

        {visibleStudents.length === 0 ? (
          <div className="px-6 py-12 text-center">
            <p className="text-sm font-medium text-[var(--app-fg)]">
              {statusFilter === "active"
                ? "Nenhum aluno ativo na turma ainda"
                : "Nenhum aluno arquivado"}
            </p>
            <p className="mt-1 text-xs text-[var(--app-fg-muted)]">
              {statusFilter === "active"
                ? "Gere um código de convite e compartilhe com seu aluno."
                : "Alunos arquivados aparecem aqui caso queira reativá-los."}
            </p>
            {statusFilter === "active" ? (
              <button
                type="button"
                onClick={() => setInvitesOpen(true)}
                className="mt-4 inline-flex h-8 items-center gap-1.5 rounded-md bg-vitta-blue px-3 text-xs font-medium text-white hover:opacity-90"
              >
                <UserPlus className="h-3.5 w-3.5" />
                Gerar convite
              </button>
            ) : null}
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-[var(--app-border)] text-xs text-[var(--app-fg-muted)]">
                <tr>
                  <th className="px-4 py-2.5 font-medium">Aluno</th>
                  <th className="px-4 py-2.5 font-medium">Sinal</th>
                  <th className="px-4 py-2.5 font-medium">Semana</th>
                  <th className="px-4 py-2.5 font-medium">Treinos ativos</th>
                  <th className="px-4 py-2.5 text-right font-medium">Ações</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[var(--app-border)]">
                {visibleStudents.map((student) => {
                  const signal = signalBadge(student);
                  return (
                  <tr key={student.link_id} className="hover:bg-[var(--app-surface-muted)]/40">
                    <td className="px-4 py-3">
                      <div className="flex items-center gap-3">
                        <div className="flex h-8 w-8 shrink-0 items-center justify-center overflow-hidden rounded-full border border-[var(--app-border)] bg-[var(--app-surface-muted)] font-mono text-xs font-medium">
                          {student.profile.avatar_url ? (
                            // eslint-disable-next-line @next/next/no-img-element
                            <img
                              src={student.profile.avatar_url}
                              alt={student.profile.full_name}
                              className="h-full w-full object-cover"
                            />
                          ) : (
                            initialsFromName(student.profile.full_name)
                          )}
                        </div>
                        <div className="min-w-0">
                          <Link
                            href={`/app/alunos/${student.student_id}`}
                            className="block truncate text-sm font-medium text-[var(--app-fg)] hover:text-vitta-blue hover:underline"
                          >
                            {student.profile.full_name}
                          </Link>
                          <p className="truncate text-xs text-[var(--app-fg-muted)]">
                            {student.profile.handle ? `@${student.profile.handle}` : "Sem handle"}
                            {student.notes ? ` · ${student.notes}` : ""}
                          </p>
                        </div>
                      </div>
                    </td>
                    <td className="px-4 py-3">
                      <span
                        className={`inline-flex max-w-[180px] items-center truncate rounded-md px-2 py-0.5 text-[11px] font-semibold ${signal.className}`}
                        title={signal.label}
                      >
                        {signal.label}
                      </span>
                    </td>
                    <td className="px-4 py-3 font-mono text-xs tabular-nums text-[var(--app-fg)]">
                      {student.sessions_this_week}/{student.weekly_goal}
                    </td>
                    <td className="px-4 py-3 font-mono text-xs tabular-nums text-[var(--app-fg)]">
                      <Link
                        href={`/app/alunos/${student.student_id}?aba=treinos`}
                        className="inline-block min-w-8 py-1 text-vitta-blue underline underline-offset-2"
                        aria-label={`${student.active_workouts_count} treinos ativos de ${student.profile.full_name}`}
                      >
                        {student.active_workouts_count}
                      </Link>
                    </td>
                    <td className="px-4 py-3">
                      <div className="flex items-center justify-end gap-1.5">
                        <Link
                          href={`/app/alunos/${student.student_id}`}
                          className="inline-flex h-7 items-center gap-1 rounded-md border border-[var(--app-border)] px-2 text-xs font-medium text-[var(--app-fg)] transition-colors hover:bg-[var(--app-surface-muted)]"
                        >
                          <BarChart3 className="h-3 w-3" />
                          Progresso
                        </Link>
                        <Link
                          href={`/app/alunos/${student.student_id}?aba=treinos`}
                          className="inline-flex h-7 items-center gap-1 rounded-md border border-[var(--app-border)] px-2 text-xs font-medium text-[var(--app-fg)] transition-colors hover:bg-[var(--app-surface-muted)]"
                        >
                          <ListChecks className="h-3 w-3" />
                          Treinos
                        </Link>
                        {student.status === "active" ? (
                          <Link
                            href={`/app/treinos/novo?student=${student.student_id}`}
                            className="inline-flex h-7 items-center gap-1 rounded-md border border-[var(--app-border)] px-2 text-xs font-medium text-[var(--app-fg)] transition-colors hover:bg-[var(--app-surface-muted)]"
                          >
                            <Dumbbell className="h-3 w-3" />
                            Montar treino
                          </Link>
                        ) : null}
                        <button
                          type="button"
                          onClick={() => openEdit(student)}
                          className="rounded-md p-1.5 text-[var(--app-fg-muted)] transition-colors hover:bg-[var(--app-surface-muted)] hover:text-[var(--app-fg)]"
                          aria-label={`Editar ${student.profile.full_name}`}
                          title="Editar meta e notas"
                        >
                          <Pencil className="h-3.5 w-3.5" />
                        </button>
                        <button
                          type="button"
                          disabled={busyId === student.student_id}
                          onClick={() => handleToggleStatus(student)}
                          className="rounded-md p-1.5 text-[var(--app-fg-muted)] transition-colors hover:bg-[var(--app-surface-muted)] hover:text-[var(--app-fg)] disabled:opacity-50"
                          aria-label={
                            student.status === "active"
                              ? `Arquivar ${student.profile.full_name}`
                              : `Reativar ${student.profile.full_name}`
                          }
                          title={student.status === "active" ? "Arquivar" : "Reativar"}
                        >
                          {student.status === "active" ? (
                            <Archive className="h-3.5 w-3.5" />
                          ) : (
                            <RotateCcw className="h-3.5 w-3.5" />
                          )}
                        </button>
                      </div>
                    </td>
                  </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <InvitesDrawer
        open={invitesOpen}
        onClose={() => setInvitesOpen(false)}
        invites={invites}
        onChange={setInvites}
      />

      {editing ? (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4 backdrop-blur-[1px]"
          role="dialog"
          aria-modal="true"
          aria-label="Editar aluno"
          onClick={() => setEditing(null)}
        >
          <form
            onSubmit={handleSaveEdit}
            className="w-full max-w-sm space-y-4 rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] p-5 shadow-xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between">
              <h2 className="text-sm font-semibold">
                {editing.profile.full_name}
              </h2>
              <button
                type="button"
                onClick={() => setEditing(null)}
                className="rounded-md p-1 text-[var(--app-fg-muted)] hover:bg-[var(--app-surface-muted)]"
                aria-label="Fechar"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <label className="block text-xs">
              <span className="text-[var(--app-fg-muted)]">
                Meta semanal (treinos por semana)
              </span>
              <input
                type="number"
                min={1}
                max={7}
                value={editGoal}
                onChange={(e) => setEditGoal(Number(e.target.value))}
                className="mt-1 w-full rounded-md border border-[var(--app-border)] bg-[var(--app-bg)] px-2.5 py-1.5 font-mono text-sm tabular-nums focus:border-vitta-blue focus:outline-none"
              />
            </label>

            <label className="block text-xs">
              <span className="text-[var(--app-fg-muted)]">Notas internas</span>
              <textarea
                rows={3}
                maxLength={500}
                value={editNotes}
                onChange={(e) => setEditNotes(e.target.value)}
                placeholder="Restrições, objetivo atual, observações..."
                className="mt-1 w-full rounded-md border border-[var(--app-border)] bg-[var(--app-bg)] px-2.5 py-1.5 text-sm focus:border-vitta-blue focus:outline-none"
              />
            </label>

            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setEditing(null)}
                className="rounded-md border border-[var(--app-border)] px-3 py-1.5 text-xs font-medium text-[var(--app-fg-muted)] hover:bg-[var(--app-surface-muted)]"
              >
                Cancelar
              </button>
              <button
                type="submit"
                disabled={saving}
                className="rounded-md bg-vitta-blue px-3 py-1.5 text-xs font-medium text-white hover:opacity-90 disabled:opacity-60"
              >
                {saving ? "Salvando..." : "Salvar"}
              </button>
            </div>
          </form>
        </div>
      ) : null}
    </div>
  );
}
