import { redirect } from "next/navigation";
import { AppTopbar } from "@/components/layout/app-topbar";
import { WorkoutsListClient } from "@/components/coach/workouts-list-client";
import { getAppNavItems } from "@/lib/app-nav";
import { hydrateWorkouts } from "@/lib/api/workouts";
import { requireUserProfile } from "@/lib/auth/session";
import type { StudentOption } from "@/lib/workout-groups";

export const dynamic = "force-dynamic";

export default async function CoachWorkoutsPage() {
  const { supabase, user, profile, role, displayName } = await requireUserProfile();

  if (role !== "coach") {
    redirect("/app");
  }

  const [workoutsRes, linksRes] = await Promise.all([
    supabase
      .from("workouts")
      .select(
        "id, coach_id, student_id, title, coach_note, estimated_minutes, sort_order, is_active, created_at, updated_at"
      )
      .eq("coach_id", user.id)
      .order("updated_at", { ascending: false }),
    supabase
      .from("coach_students")
      .select("student_id")
      .eq("coach_id", user.id)
      .eq("status", "active"),
  ]);

  const studentIds = (linksRes.data ?? []).map((l) => l.student_id);
  const [hydrated, studentProfilesRes] = await Promise.all([
    hydrateWorkouts(supabase, workoutsRes.data ?? [], { includeStudent: true }),
    studentIds.length > 0
      ? supabase
          .from("profiles")
          .select("id, full_name, handle")
          .in("id", studentIds)
      : Promise.resolve({ data: [], error: null }),
  ]);

  // Sem a turma, todo treino enviado pareceria de aluno arquivado.
  const failed = Boolean(
    workoutsRes.error || linksRes.error || hydrated.error || studentProfilesRes.error
  );

  const students: StudentOption[] = (studentProfilesRes.data ?? []).map((p) => ({
    id: p.id,
    full_name: p.full_name?.trim() || "Aluno",
    handle: p.handle ?? null,
  }));

  return (
    <div className="min-h-screen bg-[var(--app-bg)] text-[var(--app-fg)]">
      <AppTopbar
        role={role}
        mode="app"
        navItems={getAppNavItems(role)}
        activeNavId="treinos"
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
        {failed ? (
          <p role="alert" className="text-sm text-[var(--app-fg-muted)]">
            Não foi possível carregar os treinos.
          </p>
        ) : (
          <WorkoutsListClient
            initialWorkouts={hydrated.data ?? []}
            students={students}
          />
        )}
      </main>
    </div>
  );
}
