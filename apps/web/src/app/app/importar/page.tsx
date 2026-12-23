import { redirect } from "next/navigation";
import { AppTopbar } from "@/components/layout/app-topbar";
import { ImportClient } from "@/components/import/import-client";
import { getAppNavItems } from "@/lib/app-nav";
import { requireUserProfile } from "@/lib/auth/session";

export const dynamic = "force-dynamic";

export default async function ImportPage() {
  const { user, profile, role, displayName } = await requireUserProfile();
  if (role === "coach") {
    redirect("/app");
  }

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
      <main className="mx-auto max-w-3xl px-6 py-6">
        <ImportClient />
      </main>
    </div>
  );
}
