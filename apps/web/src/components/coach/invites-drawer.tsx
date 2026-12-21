"use client";

import { useState } from "react";
import { Check, Copy, Plus, Trash2, X } from "lucide-react";
import type { CoachInviteRow } from "@/lib/supabase/types";

type InvitesDrawerProps = {
  open: boolean;
  onClose: () => void;
  invites: CoachInviteRow[];
  onChange: (next: CoachInviteRow[]) => void;
};

function isInviteExpired(invite: CoachInviteRow): boolean {
  return new Date(invite.expires_at).getTime() <= Date.now();
}

function formatExpiry(dateIso: string): string {
  return new Intl.DateTimeFormat("pt-BR", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
  }).format(new Date(dateIso));
}

export function InvitesDrawer({
  open,
  onClose,
  invites,
  onChange,
}: InvitesDrawerProps) {
  const [expiresInDays, setExpiresInDays] = useState(7);
  const [maxUses, setMaxUses] = useState(1);
  const [creating, setCreating] = useState(false);
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const [copiedId, setCopiedId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  if (!open) return null;

  async function handleCreate(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    setCreating(true);

    try {
      const res = await fetch("/api/v1/invites", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          expires_in_days: Number(expiresInDays),
          max_uses: Number(maxUses),
        }),
      });
      const json = await res.json();
      if (!res.ok || !json.ok) {
        setError(json?.error?.message ?? "Não foi possível gerar o convite.");
        return;
      }
      onChange([json.data.invite, ...invites]);
    } catch {
      setError("Erro de rede ao gerar convite.");
    } finally {
      setCreating(false);
    }
  }

  async function handleRevoke(id: string) {
    setError(null);
    setDeletingId(id);

    try {
      const res = await fetch(`/api/v1/invites/${id}`, { method: "DELETE" });
      const json = await res.json();
      if (!res.ok || !json.ok) {
        setError(json?.error?.message ?? "Não foi possível revogar o convite.");
        return;
      }
      onChange(invites.filter((item) => item.id !== id));
    } catch {
      setError("Erro de rede ao revogar convite.");
    } finally {
      setDeletingId(null);
    }
  }

  async function handleCopy(invite: CoachInviteRow) {
    try {
      await navigator.clipboard.writeText(invite.code);
      setCopiedId(invite.id);
      setTimeout(() => {
        setCopiedId((prev) => (prev === invite.id ? null : prev));
      }, 1800);
    } catch {
      setError("Não foi possível copiar o código automaticamente.");
    }
  }

  return (
    <div
      className="fixed inset-0 z-50 flex justify-end bg-black/40 backdrop-blur-[1px]"
      role="dialog"
      aria-modal="true"
      aria-label="Convites para alunos"
      onClick={onClose}
    >
      <div
        className="flex h-full w-full max-w-md flex-col border-l border-[var(--app-border)] bg-[var(--app-surface)] text-[var(--app-fg)] shadow-xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between border-b border-[var(--app-border)] px-5 py-4">
          <div>
            <h2 className="text-sm font-semibold">Convidar aluno</h2>
            <p className="text-xs text-[var(--app-fg-muted)]">
              Gere códigos para alunos entrarem na sua turma.
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="rounded-md p-1.5 text-[var(--app-fg-muted)] transition-colors hover:bg-[var(--app-surface-muted)] hover:text-[var(--app-fg)]"
            aria-label="Fechar convites"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <form
          onSubmit={handleCreate}
          className="space-y-3 border-b border-[var(--app-border)] px-5 py-4"
        >
          <div className="grid grid-cols-2 gap-3">
            <label className="block text-xs">
              <span className="text-[var(--app-fg-muted)]">Validade (dias)</span>
              <input
                type="number"
                min={1}
                max={90}
                value={expiresInDays}
                onChange={(e) => setExpiresInDays(Number(e.target.value))}
                className="mt-1 w-full rounded-md border border-[var(--app-border)] bg-[var(--app-bg)] px-2.5 py-1.5 font-mono text-sm tabular-nums focus:border-vitta-blue focus:outline-none"
              />
            </label>

            <label className="block text-xs">
              <span className="text-[var(--app-fg-muted)]">Limite de usos</span>
              <input
                type="number"
                min={1}
                max={100}
                value={maxUses}
                onChange={(e) => setMaxUses(Number(e.target.value))}
                className="mt-1 w-full rounded-md border border-[var(--app-border)] bg-[var(--app-bg)] px-2.5 py-1.5 font-mono text-sm tabular-nums focus:border-vitta-blue focus:outline-none"
              />
            </label>
          </div>

          <button
            type="submit"
            disabled={creating}
            className="inline-flex w-full items-center justify-center gap-1.5 rounded-md bg-vitta-blue px-3 py-2 text-xs font-medium text-white transition-opacity hover:opacity-90 disabled:opacity-60"
          >
            <Plus className="h-3.5 w-3.5" />
            {creating ? "Gerando..." : "Gerar código de convite"}
          </button>

          {error ? (
            <p className="text-xs text-red-600 dark:text-red-400">{error}</p>
          ) : null}
        </form>

        <div className="flex-1 overflow-y-auto px-5 py-4">
          {invites.length === 0 ? (
            <p className="py-8 text-center text-xs text-[var(--app-fg-muted)]">
              Nenhum convite criado ainda.
            </p>
          ) : (
            <ul className="divide-y divide-[var(--app-border)]">
              {invites.map((invite) => {
                const expired = isInviteExpired(invite);
                const exhausted = invite.uses_count >= invite.max_uses;
                const inactive = expired || exhausted;

                return (
                  <li
                    key={invite.id}
                    className="flex items-center justify-between gap-3 py-3"
                  >
                    <div className="min-w-0">
                      <div className="flex items-center gap-2">
                        <span className="font-mono text-sm font-semibold tracking-wider">
                          {invite.code}
                        </span>
                        {inactive ? (
                          <span className="rounded bg-[var(--app-surface-muted)] px-1.5 py-0.5 text-[11px] text-[var(--app-fg-muted)]">
                            {exhausted ? "Esgotado" : "Expirado"}
                          </span>
                        ) : (
                          <span className="rounded bg-vitta-blue/10 px-1.5 py-0.5 text-[11px] font-medium text-vitta-blue">
                            Ativo
                          </span>
                        )}
                      </div>
                      <p className="mt-0.5 text-xs text-[var(--app-fg-muted)] tabular-nums">
                        {invite.uses_count}/{invite.max_uses} usos · vence{" "}
                        {formatExpiry(invite.expires_at)}
                      </p>
                    </div>

                    <div className="flex shrink-0 items-center gap-1">
                      <button
                        type="button"
                        onClick={() => handleCopy(invite)}
                        className="rounded-md p-1.5 text-[var(--app-fg-muted)] transition-colors hover:bg-[var(--app-surface-muted)] hover:text-[var(--app-fg)]"
                        aria-label={`Copiar código ${invite.code}`}
                        title="Copiar código"
                      >
                        {copiedId === invite.id ? (
                          <Check className="h-4 w-4 text-emerald-600" />
                        ) : (
                          <Copy className="h-4 w-4" />
                        )}
                      </button>
                      <button
                        type="button"
                        disabled={deletingId === invite.id}
                        onClick={() => handleRevoke(invite.id)}
                        className="rounded-md p-1.5 text-[var(--app-fg-muted)] transition-colors hover:bg-red-500/10 hover:text-red-600 disabled:opacity-50"
                        aria-label={`Revogar código ${invite.code}`}
                        title="Revogar convite"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </div>
                  </li>
                );
              })}
            </ul>
          )}
        </div>
      </div>
    </div>
  );
}
