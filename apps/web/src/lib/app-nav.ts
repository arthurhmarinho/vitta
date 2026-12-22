import type { TopbarNavItem } from "@/components/layout/app-topbar";
import type { UserRole } from "@/lib/supabase/types";

export function getAppNavItems(role: UserRole): TopbarNavItem[] {
  if (role === "coach") {
    return [
      { id: "turma", label: "Turma", href: "/app" },
      { id: "treinos", label: "Treinos", href: "/app/treinos" },
      { id: "biblioteca", label: "Biblioteca", href: "/app/biblioteca" },
    ];
  }

  return [
    { id: "hoje", label: "Hoje", href: "/app" },
    { id: "progresso", label: "Progresso", href: "/app/progresso" },
  ];
}
