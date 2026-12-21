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
        { id: "turma", label: "Turma", icon: "users" },
        { id: "treinos", label: "Treinos", icon: "dumbbell" },
        { id: "biblioteca", label: "Biblioteca", icon: "library" },
      ]
    : [
        { id: "hoje", label: "Hoje", icon: "clipboard" },
        { id: "evolucao", label: "Evolução", icon: "trending" },
        { id: "caderno", label: "Caderno", icon: "book" },
      ];

  const sections = isCoach
    ? ["Alunos", "Treinos", "Biblioteca"]
    : ["Treino de hoje", "Evolução", "Caderno"];

  return (
    <div className="min-h-screen bg-vitta-paper text-vitta-ink">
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

      <main className="mx-auto max-w-6xl space-y-8 px-4 py-12 sm:px-6">
        <section className="space-y-2">
          <p className="font-mono text-xs font-medium text-vitta-ink/60">
            Fase 0 · Fundação
          </p>
          <h1 className="text-balance text-3xl font-bold leading-[1.16] tracking-[-0.02em] sm:text-4xl">
            Olá, {displayName}
          </h1>
          <p className="max-w-[65ch] text-pretty text-sm leading-[1.55] text-vitta-ink/75">
            Sessão autenticada como{" "}
            <span className="font-mono font-medium">{user.email}</span>
            {profile?.handle ? (
              <>
                {" "}
                · <span className="font-mono">@{profile.handle}</span>
              </>
            ) : null}
          </p>
        </section>

        <section className="grid gap-4 sm:grid-cols-3">
          {sections.map((item) => (
            <div
              key={item}
              className="rounded-2xl border border-vitta-mono bg-white p-6"
            >
              <p className="font-mono text-xs text-vitta-ink/55">
                Em breve · Fase 1
              </p>
              <h2 className="mt-2 text-lg font-semibold leading-[1.25] tracking-[-0.01em]">
                {item}
              </h2>
            </div>
          ))}
        </section>
      </main>
    </div>
  );
}
