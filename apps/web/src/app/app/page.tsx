import Image from "next/image";
import Link from "next/link";
import { redirect } from "next/navigation";
import { createClient } from "@/lib/supabase/server";
import { SignOutButton } from "./sign-out-button";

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
    .select("full_name, role, handle")
    .eq("id", user.id)
    .maybeSingle();

  const role = profile?.role === "coach" ? "coach" : "student";
  const displayName =
    profile?.full_name?.trim() || user.email?.split("@")[0] || "Atleta";
  const isCoach = role === "coach";
  const sections = isCoach
    ? ["alunos", "treinos", "biblioteca"]
    : ["treino de hoje", "caderno", "progresso"];

  return (
    <div className="min-h-screen bg-vitta-paper text-vitta-ink">
      <header className="border-b border-vitta-mono bg-white">
        <div className="mx-auto flex max-w-5xl items-center justify-between gap-4 px-6 py-4">
          <div className="flex items-center gap-4">
            <Link href="/app" className="inline-flex items-center" aria-label="Vitta app">
              <Image
                src={isCoach ? "/brand/vitta-icone-coach.svg" : "/brand/vitta-icone-padrao.svg"}
                alt="vitta"
                width={32}
                height={32}
                className="h-8 w-8"
              />
            </Link>
            <span
              className={`rounded-full px-3 py-1 font-mono text-xs font-semibold ${
                isCoach
                  ? "bg-vitta-blue text-vitta-paper"
                  : "bg-vitta-orange text-vitta-ink"
              }`}
            >
              {isCoach ? "coach" : "aluno"}
            </span>
          </div>

          <SignOutButton />
        </div>
      </header>

      <main className="mx-auto max-w-5xl space-y-8 px-6 py-12">
        <section className="space-y-2">
          <p className="font-mono text-xs text-vitta-ink/60">fase 0 · fundação</p>
          <h1 className="text-3xl font-bold tracking-tight sm:text-4xl">
            Olá, {displayName}
          </h1>
          <p className="text-sm text-vitta-ink/75">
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
              <p className="font-mono text-xs text-vitta-ink/50">em breve · fase 1</p>
              <h2 className="mt-2 text-lg font-bold capitalize tracking-tight">{item}</h2>
            </div>
          ))}
        </section>
      </main>
    </div>
  );
}
