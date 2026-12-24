"use client";

import { useEffect, useRef, useState, type ChangeEvent, type FormEvent } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import {
  ArrowLeft,
  Camera,
  Check,
  Moon,
  Sun,
  Trash2,
} from "lucide-react";
import { AppTopbar, type TopbarNavItem } from "@/components/layout/app-topbar";
import type { UserProfileData } from "@/components/layout/user-menu";
import type { CoachSummary } from "@/lib/api/coach";
import { compressAvatar, MAX_AVATAR_INPUT_BYTES } from "@/lib/avatar";
import { createClient } from "@/lib/supabase/client";
import { applyTheme, readStoredTheme, type ThemeMode } from "@/lib/theme";

const ALLOWED_MIME_TYPES = new Set(["image/jpeg", "image/png", "image/webp"]);
const PREFS_KEY = "vitta-prefs";

type SettingsClientProps = {
  initialUser: UserProfileData;
  isAuthenticated: boolean;
  backHref: string;
  backLabel: string;
  coach: CoachSummary | null;
  coachError: boolean;
};

function getInitials(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return "V";
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

export function SettingsClient({
  initialUser,
  isAuthenticated,
  backHref,
  backLabel,
  coach,
  coachError,
}: SettingsClientProps) {
  const router = useRouter();
  const fileInputRef = useRef<HTMLInputElement>(null);
  const draftBlobRef = useRef<string | null>(null);

  const [profile, setProfile] = useState<UserProfileData>(initialUser);
  const [fullName, setFullName] = useState(initialUser.fullName);
  const [handle, setHandle] = useState(initialUser.handle ?? "");
  const [avatarPreview, setAvatarPreview] = useState<string | null>(
    initialUser.avatarUrl
  );
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [avatarRemoved, setAvatarRemoved] = useState(false);

  const [theme, setTheme] = useState<ThemeMode>("light");
  const [unit, setUnit] = useState<"kg" | "lb">("kg");

  const [saving, setSaving] = useState(false);
  const [feedback, setFeedback] = useState<{
    type: "error" | "ok";
    text: string;
  } | null>(null);

  useEffect(() => {
    setTheme(readStoredTheme());
    try {
      const raw = window.localStorage.getItem(PREFS_KEY);
      if (raw) {
        const parsed = JSON.parse(raw) as { unit?: "kg" | "lb" };
        if (parsed.unit === "kg" || parsed.unit === "lb") {
          setUnit(parsed.unit);
        }
      }
    } catch {
      // Ignora preferência inválida salva localmente.
    }
  }, []);

  useEffect(() => {
    return () => {
      if (draftBlobRef.current) {
        URL.revokeObjectURL(draftBlobRef.current);
      }
    };
  }, []);

  function handleThemeChange(nextTheme: ThemeMode) {
    setTheme(nextTheme);
    applyTheme(nextTheme);
  }

  function handleUnitChange(nextUnit: "kg" | "lb") {
    setUnit(nextUnit);
    window.localStorage.setItem(PREFS_KEY, JSON.stringify({ unit: nextUnit }));
  }

  function handleFileChange(event: ChangeEvent<HTMLInputElement>) {
    setFeedback(null);
    const file = event.target.files?.[0];
    if (!file) return;

    if (!ALLOWED_MIME_TYPES.has(file.type)) {
      setFeedback({ type: "error", text: "Envie uma imagem JPG, PNG ou WebP." });
      return;
    }

    if (file.size > MAX_AVATAR_INPUT_BYTES) {
      setFeedback({ type: "error", text: "A foto deve ter no máximo 15 MB." });
      return;
    }

    if (draftBlobRef.current) {
      URL.revokeObjectURL(draftBlobRef.current);
    }

    if (isAuthenticated) {
      const previewUrl = URL.createObjectURL(file);
      draftBlobRef.current = previewUrl;
      setAvatarPreview(previewUrl);
      setSelectedFile(file);
      setAvatarRemoved(false);
    } else {
      const reader = new FileReader();
      reader.onload = () => {
        if (typeof reader.result === "string") {
          setAvatarPreview(reader.result);
          setAvatarRemoved(false);
        }
      };
      reader.readAsDataURL(file);
    }
  }

  function handleRemoveAvatar() {
    if (draftBlobRef.current) {
      URL.revokeObjectURL(draftBlobRef.current);
      draftBlobRef.current = null;
    }
    setSelectedFile(null);
    setAvatarRemoved(true);
    setAvatarPreview(null);
    if (fileInputRef.current) {
      fileInputRef.current.value = "";
    }
  }

  async function handleSaveProfile(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setFeedback(null);

    const trimmedName = fullName.trim();
    const trimmedHandle = handle.trim().replace(/^@/, "");

    if (trimmedName.length < 2) {
      setFeedback({ type: "error", text: "Nome deve ter pelo menos 2 caracteres." });
      return;
    }

    if (trimmedHandle && !/^[a-z0-9_]{3,24}$/.test(trimmedHandle)) {
      setFeedback({
        type: "error",
        text: "Handle deve ter 3–24 caracteres (minúsculas, números ou _).",
      });
      return;
    }

    if (!isAuthenticated) {
      setProfile((prev) => ({
        ...prev,
        fullName: trimmedName,
        handle: trimmedHandle || null,
        avatarUrl: avatarRemoved ? null : avatarPreview,
      }));
      setFeedback({
        type: "ok",
        text: "Alterações aplicadas localmente no modo preview.",
      });
      return;
    }

    setSaving(true);
    try {
      let nextAvatarUrl: string | null | undefined;

      if (selectedFile) {
        let jpeg: Blob;
        try {
          jpeg = await compressAvatar(selectedFile);
        } catch {
          setFeedback({ type: "error", text: "Não foi possível ler esta imagem." });
          return;
        }

        const supabase = createClient();
        const filePath = `${profile.id}/avatar.jpg`;

        const { error: uploadError } = await supabase.storage
          .from("avatars")
          .upload(filePath, jpeg, {
            upsert: true,
            contentType: "image/jpeg",
          });

        if (uploadError) {
          setFeedback({
            type: "error",
            text: "Não foi possível enviar a foto. Tente novamente.",
          });
          return;
        }

        const { data: publicData } = supabase.storage
          .from("avatars")
          .getPublicUrl(filePath);
        nextAvatarUrl = `${publicData.publicUrl}?t=${Date.now()}`;
      } else if (avatarRemoved) {
        nextAvatarUrl = null;
      }

      const payload: {
        full_name: string;
        handle: string | null;
        avatar_url?: string | null;
      } = {
        full_name: trimmedName,
        handle: trimmedHandle || null,
      };
      if (nextAvatarUrl !== undefined) {
        payload.avatar_url = nextAvatarUrl;
      }

      const response = await fetch("/api/v1/me", {
        method: "PATCH",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload),
      });

      const body = await response.json();
      if (!response.ok || !body.ok) {
        setFeedback({
          type: "error",
          text: body?.error?.message ?? "Não foi possível atualizar o perfil.",
        });
        return;
      }

      if (selectedFile) {
        // Limpa formatos antigos sem bloquear; o storage devolve erro em vez de lançar.
        void createClient()
          .storage.from("avatars")
          .remove([`${profile.id}/avatar.png`, `${profile.id}/avatar.webp`]);
      }

      setProfile((prev) => ({
        ...prev,
        fullName: body.data.profile.full_name,
        handle: body.data.profile.handle,
        avatarUrl: body.data.profile.avatar_url,
      }));
      setAvatarPreview(body.data.profile.avatar_url);
      setSelectedFile(null);
      setAvatarRemoved(false);
      setFeedback({ type: "ok", text: "Perfil atualizado com sucesso." });
      router.refresh();
    } catch {
      setFeedback({ type: "error", text: "Falha de conexão ao salvar perfil." });
    } finally {
      setSaving(false);
    }
  }

  const navItems: TopbarNavItem[] = [
    { id: "voltar", label: backLabel, href: backHref },
    { id: "config", label: "Configurações" },
  ];

  return (
    <div className="min-h-screen bg-[var(--app-bg)] text-[var(--app-fg)]">
      <AppTopbar
        role={profile.role}
        mode={isAuthenticated ? "app" : "preview"}
        navItems={navItems}
        activeNavId="config"
        user={profile}
      />

      <main className="mx-auto max-w-3xl space-y-6 px-6 py-8">
        <div className="flex items-center justify-between gap-4">
          <div>
            <Link
              href={backHref}
              className="inline-flex items-center gap-1.5 text-xs text-[var(--app-fg-muted)] transition-colors hover:text-[var(--app-fg)]"
            >
              <ArrowLeft size={14} strokeWidth={1.5} />
              Voltar para {backLabel.toLowerCase()}
            </Link>
            <h1 className="mt-2 text-xl font-semibold leading-[1.25] tracking-[-0.015em]">
              Configurações
            </h1>
            <p className="mt-0.5 text-xs text-[var(--app-fg-muted)]">
              Gerencie sua foto, dados de perfil, aparência e preferências de treino
            </p>
          </div>
        </div>

        {/* Seção: Aparência / Tema */}
        <section className="rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
          <h2 className="text-sm font-semibold">Aparência</h2>
          <p className="mt-0.5 text-xs text-[var(--app-fg-muted)]">
            Escolha entre o tema claro e o tema escuro
          </p>

          <div className="mt-4 grid grid-cols-2 gap-3 sm:max-w-sm">
            <button
              type="button"
              onClick={() => handleThemeChange("light")}
              aria-pressed={theme === "light"}
              className={`flex items-center gap-2.5 rounded-lg border px-3.5 py-2.5 text-sm font-medium transition-colors ${
                theme === "light"
                  ? "border-[var(--app-fg)] bg-[var(--app-surface-muted)] text-[var(--app-fg)]"
                  : "border-[var(--app-border)] text-[var(--app-fg-muted)] hover:text-[var(--app-fg)]"
              }`}
            >
              <Sun size={16} strokeWidth={1.5} />
              Claro
            </button>

            <button
              type="button"
              onClick={() => handleThemeChange("dark")}
              aria-pressed={theme === "dark"}
              className={`flex items-center gap-2.5 rounded-lg border px-3.5 py-2.5 text-sm font-medium transition-colors ${
                theme === "dark"
                  ? "border-[var(--app-fg)] bg-[var(--app-surface-muted)] text-[var(--app-fg)]"
                  : "border-[var(--app-border)] text-[var(--app-fg-muted)] hover:text-[var(--app-fg)]"
              }`}
            >
              <Moon size={16} strokeWidth={1.5} />
              Escuro
            </button>
          </div>
        </section>

        {/* Seção: Perfil e Foto */}
        <section className="rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
          <h2 className="text-sm font-semibold">Perfil e foto</h2>
          <p className="mt-0.5 text-xs text-[var(--app-fg-muted)]">
            {isAuthenticated
              ? "As alterações são salvas diretamente na sua conta Supabase"
              : "Modo preview — alterações ficam visíveis nesta sessão"}
          </p>

          <form onSubmit={handleSaveProfile} className="mt-5 space-y-5">
            <div className="flex flex-wrap items-center gap-4">
              <div className="flex h-16 w-16 shrink-0 items-center justify-center overflow-hidden rounded-full border border-[var(--app-border)] bg-[var(--app-surface-muted)] font-mono text-base font-semibold">
                {avatarPreview ? (
                  // eslint-disable-next-line @next/next/no-img-element
                  <img
                    src={avatarPreview}
                    alt={fullName}
                    className="h-full w-full object-cover"
                  />
                ) : (
                  getInitials(fullName)
                )}
              </div>

              <div className="flex flex-wrap items-center gap-2">
                <input
                  ref={fileInputRef}
                  id="settings-avatar-input"
                  type="file"
                  accept="image/jpeg,image/png,image/webp"
                  onChange={handleFileChange}
                  className="sr-only"
                />
                <label
                  htmlFor="settings-avatar-input"
                  className="inline-flex cursor-pointer items-center gap-2 rounded-lg border border-[var(--app-border)] bg-[var(--app-surface)] px-3 py-2 text-xs font-medium transition-colors hover:bg-[var(--app-surface-muted)]"
                >
                  <Camera size={15} strokeWidth={1.5} />
                  Enviar foto
                </label>

                {avatarPreview ? (
                  <button
                    type="button"
                    onClick={handleRemoveAvatar}
                    className="inline-flex items-center gap-1.5 rounded-lg px-3 py-2 text-xs font-medium text-[var(--app-fg-muted)] transition-colors hover:bg-[var(--app-surface-muted)] hover:text-[var(--app-fg)]"
                  >
                    <Trash2 size={15} strokeWidth={1.5} />
                    Remover
                  </button>
                ) : null}

                <p className="w-full text-[11px] text-[var(--app-fg-muted)]">
                  JPG, PNG ou WebP até 15 MB
                </p>
              </div>
            </div>

            {feedback ? (
              <div
                role={feedback.type === "error" ? "alert" : "status"}
                className={`flex items-center gap-2 rounded-lg border px-3.5 py-2.5 text-xs ${
                  feedback.type === "error"
                    ? "border-vitta-orange/40 bg-vitta-orange/10 text-[var(--app-fg)]"
                    : "border-emerald-500/30 bg-emerald-500/10 text-emerald-700 dark:text-emerald-300"
                }`}
              >
                {feedback.type === "ok" ? <Check size={14} strokeWidth={2} /> : null}
                {feedback.text}
              </div>
            ) : null}

            <div className="grid gap-4 sm:grid-cols-2">
              <div className="space-y-1.5">
                <label htmlFor="settings-name" className="block text-xs font-medium">
                  Nome completo
                </label>
                <input
                  id="settings-name"
                  type="text"
                  value={fullName}
                  onChange={(event) => setFullName(event.target.value)}
                  className="w-full rounded-lg border border-[var(--app-border)] bg-[var(--app-surface)] px-3 py-2 text-base text-[var(--app-fg)] outline-none transition-colors focus:border-[var(--app-fg)] sm:text-sm"
                />
              </div>

              <div className="space-y-1.5">
                <label htmlFor="settings-handle" className="block text-xs font-medium">
                  Handle
                </label>
                <input
                  id="settings-handle"
                  type="text"
                  value={handle}
                  onChange={(event) => setHandle(event.target.value)}
                  placeholder="ex.: marina_souza"
                  className="w-full rounded-lg border border-[var(--app-border)] bg-[var(--app-surface)] px-3 py-2 font-mono text-base text-[var(--app-fg)] outline-none transition-colors placeholder:text-[var(--app-fg-muted)] focus:border-[var(--app-fg)] sm:text-sm"
                />
              </div>
            </div>

            <div className="flex justify-end">
              <button
                type="submit"
                disabled={saving}
                className="rounded-lg bg-[var(--app-fg)] px-4 py-2 text-xs font-medium text-[var(--app-bg)] transition-opacity hover:opacity-90 disabled:opacity-60"
              >
                {saving ? "Salvando…" : "Salvar perfil"}
              </button>
            </div>
          </form>
        </section>

        {isAuthenticated && profile.role === "student" ? (
          <section className="rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
            <h2 className="text-sm font-semibold">Seu coach</h2>
            {coachError ? (
              <p className="mt-2 text-xs text-[var(--app-fg-muted)]">
                Não foi possível carregar seu coach agora.
              </p>
            ) : coach ? (
              <div className="mt-4 flex items-center gap-3">
                <span className="flex h-10 w-10 shrink-0 items-center justify-center overflow-hidden rounded-full border border-[var(--app-border)] bg-[var(--app-surface-muted)] font-mono text-xs font-semibold">
                  {coach.avatar_url ? (
                    // eslint-disable-next-line @next/next/no-img-element
                    <img src={coach.avatar_url} alt="" className="h-full w-full object-cover" />
                  ) : (
                    getInitials(coach.full_name)
                  )}
                </span>
                <div className="min-w-0">
                  <p className="truncate text-sm font-medium">{coach.full_name}</p>
                  {coach.handle ? (
                    <p className="truncate font-mono text-xs text-[var(--app-fg-muted)]">
                      @{coach.handle}
                    </p>
                  ) : null}
                </div>
              </div>
            ) : (
              <p className="mt-2 text-xs text-[var(--app-fg-muted)]">
                Você ainda não tem um coach.{" "}
                <Link href="/app" className="font-medium text-[var(--app-fg)] underline">
                  Conectar com código
                </Link>
              </p>
            )}
          </section>
        ) : null}

        {/* Seção: Preferências de treino */}
        <section className="rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
          <h2 className="text-sm font-semibold">Preferências de treino</h2>
          <p className="mt-0.5 text-xs text-[var(--app-fg-muted)]">
            Padrão aplicado aos gráficos
          </p>

          <div className="mt-4">
            <fieldset className="space-y-2">
              <legend className="text-xs font-medium">Unidade de carga</legend>
              <div className="inline-flex rounded-lg border border-[var(--app-border)] bg-[var(--app-surface-muted)] p-0.5">
                {(["kg", "lb"] as const).map((option) => (
                  <button
                    key={option}
                    type="button"
                    onClick={() => handleUnitChange(option)}
                    aria-pressed={unit === option}
                    className={`rounded-md px-3.5 py-1.5 font-mono text-xs font-medium transition-colors ${
                      unit === option
                        ? "bg-[var(--app-surface)] text-[var(--app-fg)] shadow-xs"
                        : "text-[var(--app-fg-muted)] hover:text-[var(--app-fg)]"
                    }`}
                  >
                    {option}
                  </button>
                ))}
              </div>
            </fieldset>
          </div>
        </section>
      </main>
    </div>
  );
}
