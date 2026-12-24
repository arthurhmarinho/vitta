import type { SupabaseClient } from "@supabase/supabase-js";
import type { Database } from "@/lib/supabase/types";

export type CoachSummary = {
  id: string;
  full_name: string;
  handle: string | null;
  avatar_url: string | null;
};

export async function loadActiveCoach(
  supabase: SupabaseClient<Database>,
  studentId: string
): Promise<{ weeklyGoal: number | null; coach: CoachSummary | null; error: boolean }> {
  const failed = { weeklyGoal: null, coach: null, error: true };

  const { data: link, error: linkError } = await supabase
    .from("coach_students")
    .select("weekly_goal, coach_id")
    .eq("student_id", studentId)
    .eq("status", "active")
    .order("updated_at", { ascending: false })
    .limit(1)
    .maybeSingle();

  if (linkError) return failed;
  if (!link) return { weeklyGoal: null, coach: null, error: false };

  const { data: profile, error: profileError } = await supabase
    .from("profiles")
    .select("id, full_name, handle, avatar_url")
    .eq("id", link.coach_id)
    .maybeSingle();

  if (profileError) return failed;

  return {
    weeklyGoal: link.weekly_goal,
    coach: profile
      ? {
          id: profile.id,
          full_name: profile.full_name,
          handle: profile.handle,
          avatar_url: profile.avatar_url,
        }
      : null,
    error: false,
  };
}
