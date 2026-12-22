import { notFound, redirect } from "next/navigation";
import { AppTopbar } from "@/components/layout/app-topbar";
import { StudentProgressClient } from "@/components/coach/student-progress-client";
import { loadStudentProgress, parseWeeksParam } from "@/lib/api/progress-loader";
import { getAppNavItems } from "@/lib/app-nav";
import { requireUserProfile } from "@/lib/auth/session";
import { uuidSchema } from "@/lib/schemas/common";

export const dynamic = "force-dynamic";

type StudentProgressPageProps = {
  params: Promise<{ studentId: string }>;
  searchParams: Promise<{ weeks?: string | string[] }>;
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
  const weeks = parseWeeksParam(query.weeks);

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

  const { data: progress } = await loadStudentProgress(
    supabase,
    {
      id: studentId,
      full_name: studentProfile?.full_name?.trim() || "Aluno",
      handle: studentProfile?.handle ?? null,
      avatar_url: studentProfile?.avatar_url ?? null,
      weekly_goal: link.weekly_goal,
    },
    weeks
  );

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
        {progress ? (
          <StudentProgressClient
            mode="coach"
            progress={progress}
            basePath={`/app/alunos/${studentId}`}
          />
        ) : (
          <p className="text-sm text-[var(--app-fg-muted)]">
            Não foi possível carregar o progresso deste aluno.
          </p>
        )}
      </main>
    </div>
  );
}
