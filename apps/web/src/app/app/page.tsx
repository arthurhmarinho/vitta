import { redirect } from "next/navigation";
import { AppTopbar, type TopbarNavItem } from "@/components/layout/app-topbar";
import { createClient } from "@/lib/supabase/server";

export const dynamic = "force-dynamic";

export default async function AppHomePage() {
  const supabase = await createClient();
  const {
    data: { user },
  } = await supabase.auth.getUser();

  if (!user) {
    redirect("/login");
  }

  const { data: profile } = await supabase
    .from("profiles")
    .select("full_name, role, handle, avatar_url")
    .eq("id", user.id)
    .maybeSingle();

  const role = profile?.role === "coach" ? "coach" : "student";
  const displayName =
    profile?.full_name?.trim() || user.email?.split("@")[0] || "Atleta";
  const isCoach = role === "coach";

  const navItems: TopbarNavItem[] = isCoach
    ? [
        { id: "turma", label: "Turma" },
        { id: "treinos", label: "Treinos" },
        { id: "biblioteca", label: "Biblioteca" },
      ]
    : [
        { id: "hoje", label: "Hoje" },
        { id: "evolucao", label: "Evolução" },
        { id: "caderno", label: "Caderno" },
      ];

  const sections = isCoach
    ? ["Alunos", "Treinos", "Biblioteca"]
    : ["Treino de hoje", "Evolução", "Caderno"];

  return (
    <div className="min-h-screen bg-[var(--app-bg)] text-[var(--app-fg)]">
      <AppTopbar
        role={role}
        mode="app"
        navItems={navItems}
        activeNavId={navItems[0].id}
        user={{
          id: user.id,
          fullName: displayName,
          handle: profile?.handle ?? null,
          email: user.email ?? null,
          avatarUrl: profile?.avatar_url ?? null,
          role,
        }}
      />

      <main className="mx-auto max-w-5xl space-y-5 px-6 py-6">
        <section>
          <h1 className="text-xl font-semibold leading-[1.25] tracking-[-0.015em]">
            Olá, {displayName}
          </h1>
          <p className="mt-0.5 text-xs text-[var(--app-fg-muted)]">
            {user.email}
            {profile?.handle ? ` · @${profile.handle}` : ""}
            {" · "}
            {isCoach ? "Coach" : "Aluno"}
          </p>
        </section>

        <section className="grid gap-4 sm:grid-cols-3">
          {sections.map((item) => (
            <div
              key={item}
              className="rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] p-5"
            >
              <p className="font-mono text-xs text-[var(--app-fg-muted)]">
                Em breve · Fase 1
              </p>
              <h2 className="mt-1.5 text-sm font-semibold text-[var(--app-fg)]">
                {item}
              </h2>
            </div>
          ))}
        </section>
      </main>
    </div>
  );
}
