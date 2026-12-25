"use client";

import { useState, type AnchorHTMLAttributes, type ReactNode } from "react";
import { formatDeltaKg, formatKg, formatPct, formatRpe } from "@/lib/format";
import type { ProgressSeriesSet, ProgressSummary } from "@/lib/progress";

export const CARD = "rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)]";

/** Para onde o foco vai depois da troca: o título do nível, ou a aba escolhida no gráfico. */
export const pendingFocus: { current: "title" | "tab" | null } = { current: null };

type ProgressLinkProps = AnchorHTMLAttributes<HTMLAnchorElement> & {
  href: string;
  focus?: "title" | "tab";
};

/** Link real (abre em nova aba); o clique simples só troca a URL, sem buscar de novo. */
export function ProgressLink({ href, focus = "title", children, ...props }: ProgressLinkProps) {
  return (
    <a
      {...props}
      href={href}
      onClick={(event) => {
        if (event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
        event.preventDefault();
        // clicar no item atual não empilha histórico nem deixa foco pendente
        if (href === window.location.pathname + window.location.search) return;
        pendingFocus.current = focus;
        window.history.pushState(null, "", href);
      }}
    >
      {children}
    </a>
  );
}

export function Trail({ items }: { items: { label: string; href?: string }[] }) {
  return (
    <nav aria-label="Nível do progresso">
      <ol className="flex flex-wrap items-center gap-x-2 gap-y-1 text-xs text-[var(--app-fg-muted)]">
        {items.map((item, index) => {
          const current = index === items.length - 1;
          return (
            <li key={index} className="flex min-w-0 items-center gap-2">
              {index > 0 ? <span aria-hidden="true">/</span> : null}
              {item.href && !current ? (
                <ProgressLink href={item.href} className="break-words underline-offset-2 hover:underline">
                  {item.label}
                </ProgressLink>
              ) : (
                <span
                  aria-current={current ? "page" : undefined}
                  className={`break-words ${current ? "font-medium text-[var(--app-fg)]" : ""}`}
                >
                  {item.label}
                </span>
              )}
            </li>
          );
        })}
      </ol>
    </nav>
  );
}

export function LevelTitle({ children }: { children: ReactNode }) {
  return (
    <h2 id="progress-title" tabIndex={-1} className="break-words text-lg font-semibold outline-none">
      {children}
    </h2>
  );
}

export function SummaryStats({ summary }: { summary: ProgressSummary }) {
  const stats = [
    ["Progresso médio", formatPct(summary.progress_pct)],
    ["PSE médio", formatRpe(summary.avg_rpe)],
    ["Sessões", String(summary.sessions_count)],
  ];
  return (
    <div className="space-y-2">
      <dl className={`${CARD} grid grid-cols-3 divide-x divide-[var(--app-border)]`}>
        {stats.map(([label, value]) => (
          <div key={label} className="flex flex-col justify-between gap-1 px-3 py-3 sm:px-5">
            <dt className="text-[11px] text-[var(--app-fg-muted)]">{label}</dt>
            <dd className="font-mono text-lg font-medium tabular-nums">{value}</dd>
          </div>
        ))}
      </dl>
      <p className="text-[11px] text-[var(--app-fg-muted)]">
        {summary.progress_pct === null
          ? "Precisa de duas sessões do mesmo exercício com carga."
          : "Progresso médio: quanto a carga máxima de cada exercício mudou, em média, da primeira à última sessão do período."}
      </p>
    </div>
  );
}

export function DeltaBadge({ value }: { value: number }) {
  return (
    <span
      className={`shrink-0 rounded px-1.5 py-0.5 font-mono text-[11px] font-medium tabular-nums ${
        value > 0
          ? "bg-emerald-500/10 text-emerald-700 dark:text-emerald-400"
          : "bg-[var(--app-surface-muted)] text-[var(--app-fg-muted)]"
      }`}
    >
      {formatDeltaKg(value)}
    </span>
  );
}

export function SetList({ sets }: { sets: ProgressSeriesSet[] }) {
  return (
    <ol className="space-y-1 font-mono text-xs tabular-nums">
      {sets.map((set) => (
        <li key={set.set_number} className="flex flex-wrap gap-x-3">
          <span className="w-7 text-[var(--app-fg-muted)]">
            <span className="sr-only">Série </span>
            {set.set_number}ª
          </span>
          <span className="w-20">
            <span className="sr-only">carga </span>
            {formatKg(set.load_kg)}
          </span>
          <span className="w-10">
            <span aria-hidden="true">× </span>
            {set.reps || "—"}
            <span className="sr-only"> repetições</span>
          </span>
          <span className="w-14">PSE {set.rpe ?? "—"}</span>
          {set.notes ? (
            <span className="min-w-0 flex-1 basis-32 break-words font-sans text-[var(--app-fg-muted)]">
              <span className="sr-only">nota: </span>
              {set.notes}
            </span>
          ) : null}
        </li>
      ))}
    </ol>
  );
}

/** Mostra 10 itens e revela mais 10 a cada clique. */
export function Paged<T>({ items, children }: { items: T[]; children: (visible: T[]) => ReactNode }) {
  const [count, setCount] = useState(10);
  return (
    <>
      {children(items.slice(0, count))}
      {items.length > count ? (
        <button
          type="button"
          onClick={() => setCount(count + 10)}
          className="h-9 w-full rounded-md border border-[var(--app-border)] bg-[var(--app-surface)] text-xs font-medium hover:bg-[var(--app-surface-muted)]"
        >
          Mostrar mais 10
        </button>
      ) : null}
    </>
  );
}
