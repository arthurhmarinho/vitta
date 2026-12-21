import { AppTopbar } from "@/components/layout/app-topbar";
import {
  RosterClient,
  type RosterStudent,
} from "@/components/coach/roster-client";
import { StudentHomeClient } from "@/components/student/student-home-client";
import { getAppNavItems } from "@/lib/app-nav";
import { hydrateWorkouts } from "@/lib/api/workouts";
import { requireUserProfile } from "@/lib/auth/session";

export const dynamic = "force-dynamic";

export default async function AppHomePage() {
  const { supabase, user, profile, role, displayName } = await requireUserProfile();
  const isCoach = role === "coach";
  const navItems = getAppNavItems(role);

  const topbar = (
    <AppTopbar
      role={role}
      mode="app"
      navItems={navItems}
      activeNavId={navItems[0].id}
      user={{
        id: user.id,
        fullName: displayName,
        handle: profile?.handle ?? null,
        email: user.email,
        avatarUrl: profile?.avatar_url ?? null,
        role,
      }}
    />
  );

  if (isCoach) {
    const [linksRes, invitesRes, workoutsRes] = await Promise.all([
      supabase
        .from("coach_students")
        .select("id, student_id, status, weekly_goal, notes, created_at")
        .eq("coach_id", user.id)
        .order("created_at", { ascending: false }),
      supabase
        .from("coach_invites")
        .select("id, coach_id, code, expires_at, max_uses, uses_count, created_at")
        .eq("coach_id", user.id)
        .order("created_at", { ascending: false }),
      supabase
        .from("workouts")
        .select("student_id")
        .eq("coach_id", user.id)
        .eq("is_active", true)
        .not("student_id", "is", null),
    ]);

    const links = linksRes.data ?? [];
    const studentIds = links.map((l) => l.student_id);

    const profilesRes =
      studentIds.length > 0
        ? await supabase
            .from("profiles")
            .select("id, full_name, handle, avatar_url")
            .in("id", studentIds)
        : { data: [] };

    const profileMap = new Map(
      (profilesRes.data ?? []).map((p) => [p.id, p])
    );
    const workoutCountMap = new Map<string, number>();
    for (const w of workoutsRes.data ?? []) {
      if (w.student_id) {
        workoutCountMap.set(w.student_id, (workoutCountMap.get(w.student_id) ?? 0) + 1);
      }
    }

    const students: RosterStudent[] = links.map((link) => {
      const p = profileMap.get(link.student_id);
      return {
        link_id: link.id,
        student_id: link.student_id,
        status: link.status,
        weekly_goal: link.weekly_goal,
        notes: link.notes,
        created_at: link.created_at,
        profile: {
          id: link.student_id,
          full_name: p?.full_name?.trim() || "Aluno",
          handle: p?.handle ?? null,
          avatar_url: p?.avatar_url ?? null,
        },
        active_workouts_count: workoutCountMap.get(link.student_id) ?? 0,
      };
    });

    return (
      <div className="min-h-screen bg-[var(--app-bg)] text-[var(--app-fg)]">
        {topbar}
        <main className="mx-auto max-w-5xl px-6 py-6">
          <RosterClient
            initialStudents={students}
            initialInvites={invitesRes.data ?? []}
          />
        </main>
      </div>
    );
  }

  const [linksRes, workoutsRes] = await Promise.all([
    supabase
      .from("coach_students")
      .select("coach_id")
      .eq("student_id", user.id)
      .eq("status", "active")
      .limit(1)
      .maybeSingle(),
    supabase
      .from("workouts")
      .select(
        "id, coach_id, student_id, title, coach_note, estimated_minutes, sort_order, is_active, created_at, updated_at"
      )
      .eq("student_id", user.id)
      .eq("is_active", true)
      .order("sort_order", { ascending: true })
      .order("updated_at", { ascending: false }),
  ]);

  let coachName: string | null = null;
  if (linksRes.data?.coach_id) {
    const { data: coachProfile } = await supabase
      .from("profiles")
      .select("full_name")
      .eq("id", linksRes.data.coach_id)
      .maybeSingle();
    coachName = coachProfile?.full_name?.trim() || "seu coach";
  }

  const hydrated = await hydrateWorkouts(supabase, workoutsRes.data ?? [], {
    includeCoach: true,
  });

  return (
    <div className="min-h-screen bg-[var(--app-bg)] text-[var(--app-fg)]">
      {topbar}
      <main className="mx-auto max-w-5xl px-6 py-6">
        <StudentHomeClient
          hasCoach={Boolean(linksRes.data?.coach_id)}
          coachName={coachName}
          workouts={hydrated.data ?? []}
        />
      </main>
    </div>
  );
}
