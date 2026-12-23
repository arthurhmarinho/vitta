import { redirect } from "next/navigation";
import { AppTopbar } from "@/components/layout/app-topbar";
import { WorkoutBuilderClient } from "@/components/coach/workout-builder-client";
import type { StudentOption } from "@/components/coach/workouts-list-client";
import { getAppNavItems } from "@/lib/app-nav";
import { requireUserProfile } from "@/lib/auth/session";
import { uuidSchema } from "@/lib/schemas/common";

export const dynamic = "force-dynamic";

type PageProps = {
  searchParams: Promise<{ student?: string }>;
};

export default async function NewWorkoutPage({ searchParams }: PageProps) {
  const { supabase, user, profile, role, displayName } = await requireUserProfile();

  if (role !== "coach") {
    redirect("/app");
  }

  const params = await searchParams;
  const initialStudentId =
    params.student && uuidSchema.safeParse(params.student).success
      ? params.student
      : null;

  const [exercisesRes, linksRes] = await Promise.all([
    supabase
      .from("exercises")
      .select("id, coach_id, name, muscle_group, equipment, notes, created_at, updated_at")
      .or(`coach_id.is.null,coach_id.eq.${user.id}`)
      .order("muscle_group", { ascending: true })
      .order("name", { ascending: true }),
    supabase
      .from("coach_students")
      .select("student_id")
      .eq("coach_id", user.id)
      .eq("status", "active"),
  ]);

  const studentIds = (linksRes.data ?? []).map((l) => l.student_id);
  const profilesRes =
    studentIds.length > 0
      ? await supabase
          .from("profiles")
          .select("id, full_name, handle")
          .in("id", studentIds)
      : { data: [] };

  const students: StudentOption[] = (profilesRes.data ?? []).map((p) => ({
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
        <WorkoutBuilderClient
          exercisesCatalog={exercisesRes.data ?? []}
          students={students}
          initialStudentId={initialStudentId}
        />
      </main>
    </div>
  );
}
