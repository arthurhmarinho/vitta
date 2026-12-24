"use client";

import Image from "next/image";
import Link from "next/link";
import {
  UserMenu,
  type UserProfileData,
} from "@/components/layout/user-menu";
import { formatHeaderDate } from "@/lib/format";

export type TopbarNavItem = {
  id: string;
  label: string;
  href?: string;
};

type AppTopbarProps = {
  role: "coach" | "student";
  navItems: TopbarNavItem[];
  activeNavId: string;
  onSelectNav?: (id: string) => void;
  user: UserProfileData;
  mode: "app" | "preview";
};

export function AppTopbar({
  role,
  navItems,
  activeNavId,
  onSelectNav,
  user,
  mode,
}: AppTopbarProps) {
  const isCoach = role === "coach";

  function renderNavItem(item: TopbarNavItem, size: string) {
    const active = item.id === activeNavId;
    const classes = `whitespace-nowrap rounded-md px-2.5 transition-colors ${size} ${
      active
        ? "bg-[var(--app-surface-muted)] font-medium text-[var(--app-fg)]"
        : "text-[var(--app-fg-muted)] hover:bg-[var(--app-surface-muted)]/60 hover:text-[var(--app-fg)]"
    }`;
    const current = active ? "page" : undefined;

    if (item.href) {
      return (
        <Link key={item.id} href={item.href} className={classes} aria-current={current}>
          {item.label}
        </Link>
      );
    }

    return (
      <button key={item.id} type="button" onClick={() => onSelectNav?.(item.id)} className={classes} aria-current={current}>
        {item.label}
      </button>
    );
  }

  return (
    <header className="sticky top-0 z-30 border-b border-[var(--app-border)] bg-[var(--app-surface)]">
      <div className="mx-auto flex h-14 max-w-5xl items-center justify-between gap-4 px-6">
        <div className="flex shrink-0 items-center gap-3">
          <Link
            href={mode === "preview" ? "/" : "/app"}
            className="inline-flex shrink-0 items-center gap-2"
            aria-label="Vitta — início"
          >
            <Image
              src={isCoach ? "/brand/vitta-icone-coach.svg" : "/brand/vitta-icone-padrao.svg"}
              alt="vitta"
              width={26}
              height={26}
              className="h-[26px] w-[26px]"
            />
            <span className="flex flex-col items-start gap-0.5">
              <Image
                src="/brand/vitta-nome-fundo-claro.svg"
                alt=""
                width={51}
                height={20}
                className="h-5 w-auto dark:hidden"
              />
              <Image
                src="/brand/vitta-nome-fundo-escuro.svg"
                alt=""
                width={51}
                height={20}
                className="hidden h-5 w-auto dark:block"
              />
              <time
                className="whitespace-nowrap font-mono text-[10px] leading-none text-[var(--app-fg-muted)]"
                suppressHydrationWarning
              >
                {formatHeaderDate(new Date())}
              </time>
            </span>
          </Link>

          <span className="hidden text-xs text-[var(--app-fg-muted)] sm:inline" aria-hidden="true">
            /
          </span>

          <nav
            aria-label="Navegação principal"
            className="hidden items-center gap-1 sm:flex"
          >
            {navItems.map((item) => renderNavItem(item, "py-1.5 text-sm"))}
          </nav>
        </div>

        <div className="flex min-w-0 items-center gap-3">
          {mode === "preview" ? (
            <div className="inline-flex h-7 items-center rounded-md border border-[var(--app-border)] bg-[var(--app-surface-muted)] p-0.5 text-xs">
              <Link
                href="/preview/coach"
                className={`whitespace-nowrap rounded px-2 py-0.5 font-medium transition-colors ${
                  isCoach
                    ? "bg-[var(--app-surface)] text-[var(--app-fg)] shadow-[0_1px_1px_rgba(20,17,15,0.06)]"
                    : "text-[var(--app-fg-muted)] hover:text-[var(--app-fg)]"
                }`}
              >
                Coach
              </Link>
              <Link
                href="/preview/aluno"
                className={`whitespace-nowrap rounded px-2 py-0.5 font-medium transition-colors ${
                  !isCoach
                    ? "bg-[var(--app-surface)] text-[var(--app-fg)] shadow-[0_1px_1px_rgba(20,17,15,0.06)]"
                    : "text-[var(--app-fg-muted)] hover:text-[var(--app-fg)]"
                }`}
              >
                Aluno
              </Link>
            </div>
          ) : null}

          <UserMenu user={user} mode={mode} />
        </div>
      </div>
      <nav aria-label="Navegação principal" className="flex gap-1 px-4 pb-1.5 sm:hidden">
        {navItems.map((item) => renderNavItem(item, "flex min-h-10 flex-1 items-center justify-center text-sm"))}
      </nav>
    </header>
  );
}
