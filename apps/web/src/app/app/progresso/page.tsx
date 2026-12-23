import { redirect } from "next/navigation";
import { AppTopbar } from "@/components/layout/app-topbar";
import { StudentProgressClient } from "@/components/coach/student-progress-client";
import { loadStudentProgress, parseWeeksParam } from "@/lib/api/progress-loader";
import { getAppNavItems } from "@/lib/app-nav";
import { requireUserProfile } from "@/lib/auth/session";

export const dynamic = "force-dynamic";

type StudentSelfProgressPageProps = {
  searchParams: Promise<{ weeks?: string | string[] }>;
};

export default async function StudentSelfProgressPage({
  searchParams,
}: StudentSelfProgressPageProps) {
  const { supabase, user, profile, role, displayName } = await requireUserProfile();
  if (role === "coach") {
    redirect("/app");
  }

  const query = await searchParams;
  const weeks = parseWeeksParam(query.weeks);

  const { data: link } = await supabase
    .from("coach_students")
    .select("weekly_goal")
    .eq("student_id", user.id)
    .eq("status", "active")
    .order("updated_at", { ascending: false })
    .limit(1)
    .maybeSingle();

  const { data: progress } = await loadStudentProgress(
    supabase,
    {
      id: user.id,
      full_name: displayName,
      handle: profile?.handle ?? null,
      avatar_url: profile?.avatar_url ?? null,
      weekly_goal: link?.weekly_goal ?? 4,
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
        activeNavId="progresso"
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
            mode="student"
            progress={progress}
            basePath="/app/progresso"
          />
        ) : (
          <p className="text-sm text-[var(--app-fg-muted)]">
            Não foi possível carregar seu progresso.
          </p>
        )}
      </main>
    </div>
  );
}
