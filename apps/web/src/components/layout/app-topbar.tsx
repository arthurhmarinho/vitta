"use client";

import Image from "next/image";
import Link from "next/link";
import {
  UserMenu,
  type UserPreferences,
  type UserProfileData,
} from "@/components/layout/user-menu";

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
  preferences?: UserPreferences;
  onPreferencesChange?: (prefs: UserPreferences) => void;
};

export function AppTopbar({
  role,
  navItems,
  activeNavId,
  onSelectNav,
  user,
  mode,
  preferences,
  onPreferencesChange,
}: AppTopbarProps) {
  const isCoach = role === "coach";

  return (
    <header className="sticky top-0 z-30 h-14 border-b border-vitta-ink/10 bg-white">
      <div className="mx-auto flex h-full max-w-5xl items-center justify-between gap-4 px-6">
        <div className="flex min-w-0 items-center gap-3">
          <Link
            href={mode === "preview" ? "/" : "/app"}
            className="inline-flex shrink-0 items-center gap-2"
            aria-label="Vitta — início"
          >
            <Image
              src={isCoach ? "/brand/vitta-icone-coach.svg" : "/brand/vitta-icone-padrao.svg"}
              alt="vitta"
              width={22}
              height={22}
              className="h-[22px] w-[22px]"
            />
            <span className="text-sm font-semibold tracking-[-0.01em] text-vitta-ink">
              Vitta
            </span>
          </Link>

          <span className="hidden text-xs text-vitta-ink/25 sm:inline" aria-hidden="true">
            /
          </span>

          <nav
            aria-label="Navegação principal"
            className="hidden items-center gap-1 sm:flex"
          >
            {navItems.map((item) => {
              const active = item.id === activeNavId;
              const classes = `whitespace-nowrap rounded-md px-2.5 py-1.5 text-sm transition-colors ${
                active
                  ? "bg-vitta-ink/5 font-medium text-vitta-ink"
                  : "text-vitta-ink/60 hover:bg-vitta-ink/[0.03] hover:text-vitta-ink"
              }`;

              if (item.href) {
                return (
                  <Link key={item.id} href={item.href} className={classes}>
                    {item.label}
                  </Link>
                );
              }

              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => onSelectNav?.(item.id)}
                  className={classes}
                >
                  {item.label}
                </button>
              );
            })}
          </nav>
        </div>

        <div className="flex shrink-0 items-center gap-3">
          {mode === "preview" ? (
            <div className="inline-flex h-7 items-center rounded-md border border-vitta-ink/10 bg-[#F7F5F0] p-0.5 text-xs">
              <Link
                href="/preview/coach"
                className={`whitespace-nowrap rounded px-2 py-0.5 font-medium transition-colors ${
                  isCoach
                    ? "bg-white text-vitta-ink shadow-[0_1px_1px_rgba(20,17,15,0.06)]"
                    : "text-vitta-ink/55 hover:text-vitta-ink"
                }`}
              >
                Coach
              </Link>
              <Link
                href="/preview/aluno"
                className={`whitespace-nowrap rounded px-2 py-0.5 font-medium transition-colors ${
                  !isCoach
                    ? "bg-white text-vitta-ink shadow-[0_1px_1px_rgba(20,17,15,0.06)]"
                    : "text-vitta-ink/55 hover:text-vitta-ink"
                }`}
              >
                Aluno
              </Link>
            </div>
          ) : null}

          <UserMenu
            user={user}
            mode={mode}
            preferences={preferences}
            onPreferencesChange={onPreferencesChange}
          />
        </div>
      </div>
    </header>
  );
}
