import Link from "next/link";
import { notFound, redirect } from "next/navigation";
import { ArrowLeft } from "lucide-react";
import { AppTopbar } from "@/components/layout/app-topbar";
import { StudentProgressClient } from "@/components/coach/student-progress-client";
import { StudentWorkoutsClient } from "@/components/coach/student-workouts-client";
import { loadStudentProgress, parseWeeksParam } from "@/lib/api/progress-loader";
import { hydrateWorkouts } from "@/lib/api/workouts";
import { getAppNavItems } from "@/lib/app-nav";
import { requireUserProfile } from "@/lib/auth/session";
import { uuidSchema } from "@/lib/schemas/common";

export const dynamic = "force-dynamic";

type StudentProgressPageProps = {
  params: Promise<{ studentId: string }>;
  searchParams: Promise<{ weeks?: string | string[]; aba?: string | string[] }>;
};

export default async function CoachStudentProgressPage({
  params,
  searchParams,
}: StudentProgressPageProps) {
  const { supabase, user, profile, role, displayName } = await requireUserProfile();
  if (role !== "coach") {
    redirect("/app/progresso");
  }

  const { studentId } = await params;
  if (!uuidSchema.safeParse(studentId).success) {
    notFound();
  }

  const query = await searchParams;
  const { data: link } = await supabase
    .from("coach_students")
    .select("weekly_goal, status")
    .eq("coach_id", user.id)
    .eq("student_id", studentId)
    .maybeSingle();

  if (!link) {
    notFound();
  }

  const { data: studentProfile } = await supabase
    .from("profiles")
    .select("id, full_name, handle, avatar_url")
    .eq("id", studentId)
    .maybeSingle();

  const name = studentProfile?.full_name?.trim() || "Aluno";
  const tab = query.aba === "treinos" ? "treinos" : "progresso";
  const basePath = `/app/alunos/${studentId}`;

  let content;
  if (tab === "treinos") {
    const { data: rows, error } = await supabase
      .from("workouts")
      .select(
        "id, coach_id, student_id, title, coach_note, estimated_minutes, sort_order, is_active, created_at, updated_at"
      )
      .eq("coach_id", user.id)
      .eq("student_id", studentId)
      .order("sort_order", { ascending: true })
      .order("created_at", { ascending: true });
    const hydrated = await hydrateWorkouts(supabase, rows ?? []);

    content =
      error || !hydrated.data ? (
        <p role="alert" className="text-sm text-[var(--app-fg-muted)]">
          Não foi possível carregar os treinos.
        </p>
      ) : (
        <StudentWorkoutsClient
          studentId={studentId}
          active={link.status === "active"}
          initialWorkouts={hydrated.data}
        />
      );
  } else {
    const { data: progress } = await loadStudentProgress(
      supabase,
      {
        id: studentId,
        full_name: name,
        handle: studentProfile?.handle ?? null,
        avatar_url: studentProfile?.avatar_url ?? null,
        weekly_goal: link.weekly_goal,
      },
      parseWeeksParam(query.weeks)
    );

    content = progress ? (
      <StudentProgressClient mode="coach" progress={progress} basePath={basePath} />
    ) : (
      <p className="text-sm text-[var(--app-fg-muted)]">
        Não foi possível carregar o progresso deste aluno.
      </p>
    );
  }

  const navItems = getAppNavItems(role);

  return (
    <div className="min-h-screen bg-[var(--app-bg)] text-[var(--app-fg)]">
      <AppTopbar
        role={role}
        mode="app"
        navItems={navItems}
        activeNavId="turma"
        user={{
          id: user.id,
          fullName: displayName,
          handle: profile?.handle ?? null,
          email: user.email,
          avatarUrl: profile?.avatar_url ?? null,
          role,
        }}
      />
      <main className="mx-auto max-w-5xl px-6 py-6">
        <div className="mb-5 space-y-3">
          <div className="space-y-1">
            <Link
              href="/app"
              className="inline-flex items-center gap-1 text-xs text-[var(--app-fg-muted)] transition-colors hover:text-[var(--app-fg)]"
            >
              <ArrowLeft className="h-3.5 w-3.5" />
              Voltar para turma
            </Link>
            <h1 className="text-xl font-semibold leading-[1.25] tracking-[-0.015em]">{name}</h1>
            <p className="text-xs text-[var(--app-fg-muted)]">
              {studentProfile?.handle ? `@${studentProfile.handle} · ` : ""}
              Meta: {link.weekly_goal} treinos/semana
            </p>
          </div>
          <nav
            aria-label="Seções do aluno"
            className="inline-flex items-center gap-1 rounded-md bg-[var(--app-surface-muted)] p-0.5 text-xs"
          >
            {(["progresso", "treinos"] as const).map((id) => (
              <Link
                key={id}
                href={id === "treinos" ? `${basePath}?aba=treinos` : basePath}
                aria-current={tab === id ? "page" : undefined}
                className={`rounded px-2.5 py-1.5 font-medium capitalize transition-colors ${
                  tab === id
                    ? "bg-[var(--app-surface)] text-[var(--app-fg)] shadow-sm"
                    : "text-[var(--app-fg-muted)] hover:text-[var(--app-fg)]"
                }`}
              >
                {id}
              </Link>
            ))}
          </nav>
        </div>
        {content}
      </main>
    </div>
  );
}
