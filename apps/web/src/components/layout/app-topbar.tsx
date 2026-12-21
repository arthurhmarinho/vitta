"use client";

import Image from "next/image";
import Link from "next/link";
import {
  BookOpen,
  ClipboardList,
  Dumbbell,
  Library,
  TrendingUp,
  Users,
} from "lucide-react";
import {
  UserMenu,
  type UserPreferences,
  type UserProfileData,
} from "@/components/layout/user-menu";

export type TopbarNavItem = {
  id: string;
  label: string;
  icon: "users" | "dumbbell" | "library" | "clipboard" | "trending" | "book";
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

function NavIcon({ name, active }: { name: TopbarNavItem["icon"]; active: boolean }) {
  const className = active ? "text-vitta-paper" : "text-vitta-ink/60";
  switch (name) {
    case "users":
      return <Users size={16} strokeWidth={1.5} className={className} />;
    case "dumbbell":
      return <Dumbbell size={16} strokeWidth={1.5} className={className} />;
    case "library":
      return <Library size={16} strokeWidth={1.5} className={className} />;
    case "clipboard":
      return <ClipboardList size={16} strokeWidth={1.5} className={className} />;
    case "trending":
      return <TrendingUp size={16} strokeWidth={1.5} className={className} />;
    case "book":
      return <BookOpen size={16} strokeWidth={1.5} className={className} />;
  }
}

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
    <header className="sticky top-0 z-30 border-b border-vitta-mono bg-white/95 backdrop-blur-sm">
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between gap-4 px-4 sm:px-6">
        <div className="flex items-center gap-3">
          <Link
            href={mode === "preview" ? "/" : "/app"}
            className="inline-flex items-center gap-2.5"
            aria-label="Vitta — início"
          >
            <Image
              src={isCoach ? "/brand/vitta-icone-coach.svg" : "/brand/vitta-icone-padrao.svg"}
              alt="vitta"
              width={28}
              height={28}
              className="h-7 w-7"
            />
            <span className="hidden text-sm font-semibold tracking-[-0.01em] text-vitta-ink sm:inline">
              Vitta
            </span>
          </Link>
          <span className="hidden h-4 w-px bg-vitta-mono sm:inline-block" aria-hidden="true" />
          <span className="whitespace-nowrap font-mono text-xs font-medium text-vitta-ink/65">
            {isCoach ? "Coach" : "Aluno"}
          </span>
        </div>

        <nav
          aria-label="Navegação principal"
          className="hidden items-center gap-1 rounded-xl border border-vitta-mono bg-vitta-paper p-1 md:flex"
        >
          {navItems.map((item) => {
            const active = item.id === activeNavId;
            const classes = `inline-flex items-center gap-2 whitespace-nowrap rounded-lg px-3 py-1.5 text-sm font-medium transition-colors ${
              active
                ? "bg-vitta-ink text-vitta-paper"
                : "text-vitta-ink/70 hover:text-vitta-ink"
            }`;

            if (item.href) {
              return (
                <Link key={item.id} href={item.href} className={classes}>
                  <NavIcon name={item.icon} active={active} />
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
                <NavIcon name={item.icon} active={active} />
                {item.label}
              </button>
            );
          })}
        </nav>

        <div className="flex items-center gap-3">
          {mode === "preview" ? (
            <div className="hidden items-center gap-2 sm:flex">
              <div className="inline-flex rounded-lg border border-vitta-mono bg-vitta-paper p-0.5 font-mono text-xs">
                <Link
                  href="/preview/coach"
                  className={`whitespace-nowrap rounded-md px-2.5 py-1 font-medium transition-colors ${
                    isCoach
                      ? "bg-white text-vitta-ink shadow-xs"
                      : "text-vitta-ink/60 hover:text-vitta-ink"
                  }`}
                >
                  Coach
                </Link>
                <Link
                  href="/preview/aluno"
                  className={`whitespace-nowrap rounded-md px-2.5 py-1 font-medium transition-colors ${
                    !isCoach
                      ? "bg-white text-vitta-ink shadow-xs"
                      : "text-vitta-ink/60 hover:text-vitta-ink"
                  }`}
                >
                  Aluno
                </Link>
              </div>
              <span className="font-mono text-xs text-vitta-ink/50">Preview</span>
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
