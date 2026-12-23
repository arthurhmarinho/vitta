import { notFound, redirect } from "next/navigation";
import { AppTopbar } from "@/components/layout/app-topbar";
import { ImportClient } from "@/components/import/import-client";
import { getAppNavItems } from "@/lib/app-nav";
import { requireUserProfile } from "@/lib/auth/session";
import { uuidSchema } from "@/lib/schemas/common";

export const dynamic = "force-dynamic";

type ImportPageProps = {
  params: Promise<{ studentId: string }>;
};

export default async function CoachImportPage({
  params,
}: ImportPageProps) {
  const { supabase, user, profile, role, displayName } = await requireUserProfile();
  if (role !== "coach") {
    redirect("/app/progresso");
  }

  const { studentId } = await params;
  if (!uuidSchema.safeParse(studentId).success) {
    notFound();
  }

  const { data: studentProfile } = await supabase
    .from("profiles")
    .select("full_name")
    .eq("id", studentId)
    .maybeSingle();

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
      <main className="mx-auto max-w-3xl px-6 py-6">
        <ImportClient student={{ id: studentId, name: studentProfile?.full_name?.trim() || "Aluno" }} />
      </main>
    </div>
  );
}
