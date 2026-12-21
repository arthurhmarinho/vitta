import { redirect } from "next/navigation";
import { createClient } from "@/lib/supabase/server";
import type { ProfileRow, UserRole } from "@/lib/supabase/types";

export async function requireUserProfile(): Promise<{
  supabase: Awaited<ReturnType<typeof createClient>>;
  user: { id: string; email: string | null };
  profile: ProfileRow | null;
  role: UserRole;
  displayName: string;
}> {
  const supabase = await createClient();
  const {
    data: { user },
  } = await supabase.auth.getUser();

  if (!user) {
    redirect("/login");
  }

  const { data: profile } = await supabase
    .from("profiles")
    .select("id, role, full_name, handle, avatar_url, created_at, updated_at")
    .eq("id", user.id)
    .maybeSingle();

  const role: UserRole = profile?.role === "coach" ? "coach" : "student";
  const displayName =
    profile?.full_name?.trim() || user.email?.split("@")[0] || "Atleta";

  return {
    supabase,
    user: { id: user.id, email: user.email ?? null },
    profile,
    role,
    displayName,
  };
}
