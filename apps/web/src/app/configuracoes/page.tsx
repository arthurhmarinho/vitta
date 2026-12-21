import { SettingsClient } from "@/components/settings/settings-client";
import type { UserProfileData } from "@/components/layout/user-menu";
import { createClient } from "@/lib/supabase/server";

export const dynamic = "force-dynamic";

type SettingsPageProps = {
  searchParams: Promise<{ from?: string }>;
};

export default async function SettingsPage({ searchParams }: SettingsPageProps) {
  const params = await searchParams;
  let isAuthenticated = false;
  let initialUser: UserProfileData = {
    id: "preview-user",
    fullName: params.from === "coach" ? "Arthur Marinho" : "Marina Souza",
    handle: params.from === "coach" ? "arthur_coach" : "marina",
    email: params.from === "coach" ? "arthur@vitta.app" : "marina@vitta.app",
    avatarUrl: null,
    role: params.from === "coach" ? "coach" : "student",
  };

  if (
    process.env.NEXT_PUBLIC_SUPABASE_URL &&
    process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY
  ) {
    try {
      const supabase = await createClient();
      const {
        data: { user },
      } = await supabase.auth.getUser();

      if (user) {
        isAuthenticated = true;
        const { data: profile } = await supabase
          .from("profiles")
          .select("full_name, role, handle, avatar_url")
          .eq("id", user.id)
          .maybeSingle();

        initialUser = {
          id: user.id,
          fullName:
            profile?.full_name?.trim() || user.email?.split("@")[0] || "Atleta",
          handle: profile?.handle ?? null,
          email: user.email ?? null,
          avatarUrl: profile?.avatar_url ?? null,
          role: profile?.role === "coach" ? "coach" : "student",
        };
      }
    } catch {
      // Sem sessão válida, exibe preview local.
    }
  }

  const backHref = isAuthenticated
    ? "/app"
    : params.from === "coach"
      ? "/preview/coach"
      : "/preview/aluno";

  const backLabel = isAuthenticated
    ? "Início"
    : params.from === "coach"
      ? "Coach"
      : "Aluno";

  return (
    <SettingsClient
      initialUser={initialUser}
      isAuthenticated={isAuthenticated}
      backHref={backHref}
      backLabel={backLabel}
    />
  );
}
