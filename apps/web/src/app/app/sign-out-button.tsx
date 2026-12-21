"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { createClient } from "@/lib/supabase/client";

export function SignOutButton() {
  const router = useRouter();
  const [isLoading, setIsLoading] = useState(false);

  async function handleSignOut() {
    setIsLoading(true);
    try {
      const supabase = createClient();
      await supabase.auth.signOut();
      router.push("/login");
      router.refresh();
    } finally {
      setIsLoading(false);
    }
  }

  return (
    <button
      type="button"
      onClick={handleSignOut}
      disabled={isLoading}
      className="rounded-full border border-vitta-mono px-4 py-2 font-mono text-xs font-medium text-vitta-ink transition-colors hover:border-vitta-ink disabled:cursor-not-allowed disabled:opacity-60"
    >
      {isLoading ? "saindo..." : "sair"}
    </button>
  );
}
