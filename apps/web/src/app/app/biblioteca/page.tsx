import { redirect } from "next/navigation";
import { AppTopbar } from "@/components/layout/app-topbar";
import { ExercisesClient } from "@/components/coach/exercises-client";
import { getAppNavItems } from "@/lib/app-nav";
import { requireUserProfile } from "@/lib/auth/session";

export const dynamic = "force-dynamic";

export default async function CoachExercisesPage() {
  const { supabase, user, profile, role, displayName } = await requireUserProfile();

  if (role !== "coach") {
    redirect("/app");
  }

  const { data: exercises } = await supabase
    .from("exercises")
    .select("id, coach_id, name, muscle_group, equipment, notes, created_at, updated_at")
    .or(`coach_id.is.null,coach_id.eq.${user.id}`)
    .order("muscle_group", { ascending: true })
    .order("name", { ascending: true });

  return (
    <div className="min-h-screen bg-[var(--app-bg)] text-[var(--app-fg)]">
      <AppTopbar
        role={role}
        mode="app"
        navItems={getAppNavItems(role)}
        activeNavId="biblioteca"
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
        <ExercisesClient
          initialExercises={exercises ?? []}
          coachId={user.id}
        />
      </main>
    </div>
  );
}
