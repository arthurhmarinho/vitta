"use client";

import { useEffect, useRef, useState, type ChangeEvent, type FormEvent } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import {
  Camera,
  ChevronDown,
  LogOut,
  Settings,
  Trash2,
  UserRound,
  X,
} from "lucide-react";
import { compressAvatar, MAX_AVATAR_INPUT_BYTES } from "@/lib/avatar";
import { createClient } from "@/lib/supabase/client";
import type { UserRole } from "@/lib/supabase/types";

export type UserProfileData = {
  id: string;
  fullName: string;
  handle: string | null;
  email: string | null;
  avatarUrl: string | null;
  role: UserRole;
};

type UserMenuProps = {
  user: UserProfileData;
  mode: "app" | "preview";
};

const ALLOWED_MIME_TYPES = new Set(["image/jpeg", "image/png", "image/webp"]);

function getInitials(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return "V";
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

export function UserMenu({ user, mode }: UserMenuProps) {
  const router = useRouter();
  const menuRef = useRef<HTMLDivElement>(null);
  const fileInputRef = useRef<HTMLInputElement>(null);
  const appliedBlobUrlRef = useRef<string | null>(null);
  const draftBlobUrlRef = useRef<string | null>(null);

  const [menuOpen, setMenuOpen] = useState(false);
  const [activeModal, setActiveModal] = useState<"profile" | null>(null);

  const [profile, setProfile] = useState<UserProfileData>(user);
  const [draftName, setDraftName] = useState(user.fullName);
  const [draftHandle, setDraftHandle] = useState(user.handle ?? "");
  const [draftAvatarPreview, setDraftAvatarPreview] = useState<string | null>(
    user.avatarUrl
  );
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [avatarRemoved, setAvatarRemoved] = useState(false);

  const [saving, setSaving] = useState(false);
  const [signingOut, setSigningOut] = useState(false);
  const [feedback, setFeedback] = useState<{ type: "error" | "ok"; text: string } | null>(
    null
  );

  useEffect(() => {
    setProfile(user);
  }, [user]);

  useEffect(() => {
    return () => {
      if (appliedBlobUrlRef.current) {
        URL.revokeObjectURL(appliedBlobUrlRef.current);
      }
      if (
        draftBlobUrlRef.current &&
        draftBlobUrlRef.current !== appliedBlobUrlRef.current
      ) {
        URL.revokeObjectURL(draftBlobUrlRef.current);
      }
    };
  }, []);

  useEffect(() => {
    function handlePointerDown(event: MouseEvent) {
      if (menuRef.current && !menuRef.current.contains(event.target as Node)) {
        setMenuOpen(false);
      }
    }

    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape") {
        setMenuOpen(false);
        setActiveModal(null);
      }
    }

    document.addEventListener("mousedown", handlePointerDown);
    document.addEventListener("keydown", handleKeyDown);
    return () => {
      document.removeEventListener("mousedown", handlePointerDown);
      document.removeEventListener("keydown", handleKeyDown);
    };
  }, []);

  function closeProfileModal() {
    if (
      draftBlobUrlRef.current &&
      draftBlobUrlRef.current !== appliedBlobUrlRef.current
    ) {
      URL.revokeObjectURL(draftBlobUrlRef.current);
    }
    draftBlobUrlRef.current = null;
    setActiveModal(null);
  }

  function openProfileModal() {
    setDraftName(profile.fullName);
    setDraftHandle(profile.handle ?? "");
    setDraftAvatarPreview(profile.avatarUrl);
    setSelectedFile(null);
    setAvatarRemoved(false);
    draftBlobUrlRef.current = null;
    setFeedback(null);
    setMenuOpen(false);
    setActiveModal("profile");
  }

  function handleFileChange(event: ChangeEvent<HTMLInputElement>) {
    setFeedback(null);
    const file = event.target.files?.[0];
    if (!file) return;

    if (!ALLOWED_MIME_TYPES.has(file.type)) {
      setFeedback({
        type: "error",
        text: "Envie uma imagem JPG, PNG ou WebP.",
      });
      return;
    }

    if (file.size > MAX_AVATAR_INPUT_BYTES) {
      setFeedback({
        type: "error",
        text: "A foto deve ter no máximo 15 MB.",
      });
      return;
    }

    if (
      draftBlobUrlRef.current &&
      draftBlobUrlRef.current !== appliedBlobUrlRef.current
    ) {
      URL.revokeObjectURL(draftBlobUrlRef.current);
    }

    const previewUrl = URL.createObjectURL(file);
    draftBlobUrlRef.current = previewUrl;
    setSelectedFile(file);
    setAvatarRemoved(false);
    setDraftAvatarPreview(previewUrl);
  }

  function handleRemoveAvatar() {
    if (
      draftBlobUrlRef.current &&
      draftBlobUrlRef.current !== appliedBlobUrlRef.current
    ) {
      URL.revokeObjectURL(draftBlobUrlRef.current);
    }
    draftBlobUrlRef.current = null;
    setSelectedFile(null);
    setAvatarRemoved(true);
    setDraftAvatarPreview(null);
    if (fileInputRef.current) {
      fileInputRef.current.value = "";
    }
  }

  async function handleSaveProfile(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setFeedback(null);

    const trimmedName = draftName.trim();
    const trimmedHandle = draftHandle.trim().replace(/^@/, "");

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

    if (mode === "preview") {
      if (avatarRemoved) {
        if (appliedBlobUrlRef.current) {
          URL.revokeObjectURL(appliedBlobUrlRef.current);
          appliedBlobUrlRef.current = null;
        }
      } else if (draftBlobUrlRef.current) {
        if (
          appliedBlobUrlRef.current &&
          appliedBlobUrlRef.current !== draftBlobUrlRef.current
        ) {
          URL.revokeObjectURL(appliedBlobUrlRef.current);
        }
        appliedBlobUrlRef.current = draftBlobUrlRef.current;
        draftBlobUrlRef.current = null;
      }

      setProfile((prev) => ({
        ...prev,
        fullName: trimmedName,
        handle: trimmedHandle || null,
        avatarUrl: avatarRemoved ? null : draftAvatarPreview,
      }));
      setActiveModal(null);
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
      setActiveModal(null);
      router.refresh();
    } catch {
      setFeedback({ type: "error", text: "Falha de conexão ao salvar perfil." });
    } finally {
      setSaving(false);
    }
  }

  async function handleSignOut() {
    setMenuOpen(false);
    if (mode === "preview") {
      router.push("/");
      return;
    }

    setSigningOut(true);
    try {
      const supabase = createClient();
      await supabase.auth.signOut();
      router.push("/login");
      router.refresh();
    } finally {
      setSigningOut(false);
    }
  }

  const avatarBorderClass = "border-[var(--app-border)]";
  const settingsHref =
    mode === "preview"
      ? `/configuracoes?from=${profile.role === "coach" ? "coach" : "aluno"}`
      : "/configuracoes";

  return (
    <div ref={menuRef} className="relative min-w-0">
      <button
        type="button"
        onClick={() => setMenuOpen((prev) => !prev)}
        aria-expanded={menuOpen}
        aria-haspopup="menu"
        aria-label={`Abrir menu da conta de ${profile.fullName}`}
        className="inline-flex h-10 max-w-full items-center gap-2 rounded-md px-1.5 text-xs font-medium text-[var(--app-fg)] transition-colors hover:bg-[var(--app-surface-muted)] focus:outline-none focus-visible:ring-2 focus-visible:ring-[var(--app-border)]"
      >
        <span
          className={`flex h-7 w-7 shrink-0 items-center justify-center overflow-hidden rounded-full border bg-[var(--app-surface-muted)] font-mono text-[11px] font-medium text-[var(--app-fg)] ${avatarBorderClass}`}
        >
          {profile.avatarUrl ? (
            // eslint-disable-next-line @next/next/no-img-element
            <img
              src={profile.avatarUrl}
              alt={profile.fullName}
              className="h-full w-full object-cover"
            />
          ) : (
            getInitials(profile.fullName)
          )}
        </span>
        <span
          className={`min-w-0 max-w-[7rem] flex-col text-left sm:max-w-[12rem] ${
            mode === "preview" ? "hidden sm:flex" : "flex"
          }`}
        >
          <span className="truncate text-xs font-medium">{profile.fullName}</span>
          <span className="truncate font-mono text-[11px] font-normal text-[var(--app-fg-muted)]">
            {profile.handle ? `@${profile.handle}` : profile.email ?? "Sem handle"}
          </span>
        </span>
        <ChevronDown
          size={14}
          strokeWidth={1.5}
          className={`shrink-0 text-[var(--app-fg-muted)] transition-[transform] duration-150 ${
            menuOpen ? "rotate-180" : ""
          }`}
        />
      </button>

      {menuOpen ? (
        <div
          role="menu"
          className="absolute right-0 z-40 mt-2 w-64 rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] p-2 shadow-sm"
        >
          <div className="flex items-center gap-3 border-b border-[var(--app-border)] px-3 py-3">
            <span
              className={`flex h-10 w-10 shrink-0 items-center justify-center overflow-hidden rounded-full border bg-[var(--app-surface-muted)] font-mono text-xs font-semibold text-[var(--app-fg)] ${avatarBorderClass}`}
            >
              {profile.avatarUrl ? (
                // eslint-disable-next-line @next/next/no-img-element
                <img
                  src={profile.avatarUrl}
                  alt={profile.fullName}
                  className="h-full w-full object-cover"
                />
              ) : (
                getInitials(profile.fullName)
              )}
            </span>
            <div className="min-w-0 flex-1">
              <p className="truncate text-sm font-semibold text-[var(--app-fg)]">
                {profile.fullName}
              </p>
              <p className="truncate font-mono text-xs text-[var(--app-fg-muted)]">
                {profile.handle ? `@${profile.handle}` : profile.email ?? "Sem handle"}
              </p>
            </div>
          </div>

          <div className="mt-1 space-y-0.5">
            <button
              type="button"
              role="menuitem"
              onClick={openProfileModal}
              className="flex w-full items-center gap-2.5 rounded-lg px-3 py-2 text-left text-sm text-[var(--app-fg)] transition-colors hover:bg-[var(--app-surface-muted)]"
            >
              <UserRound size={16} strokeWidth={1.5} className="text-[var(--app-fg-muted)]" />
              Editar perfil e foto
            </button>

            <Link
              href={settingsHref}
              role="menuitem"
              onClick={() => setMenuOpen(false)}
              className="flex w-full items-center gap-2.5 rounded-lg px-3 py-2 text-left text-sm text-[var(--app-fg)] transition-colors hover:bg-[var(--app-surface-muted)]"
            >
              <Settings size={16} strokeWidth={1.5} className="text-[var(--app-fg-muted)]" />
              Configurações
            </Link>
          </div>

          <div className="mt-1 border-t border-[var(--app-border)] pt-1">
            <button
              type="button"
              role="menuitem"
              onClick={handleSignOut}
              disabled={signingOut}
              className="flex w-full items-center gap-2.5 rounded-lg px-3 py-2 text-left text-sm text-[var(--app-fg)] transition-colors hover:bg-vitta-orange/10 disabled:opacity-60"
            >
              <LogOut size={16} strokeWidth={1.5} className="text-vitta-orange" />
              {signingOut ? "Saindo…" : mode === "preview" ? "Voltar ao início" : "Sair"}
            </button>
          </div>
        </div>
      ) : null}

      {activeModal === "profile" ? (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-vitta-ink/40 p-4"
          role="dialog"
          aria-modal="true"
          aria-labelledby="profile-modal-title"
          onClick={closeProfileModal}
        >
          <div
            className="w-full max-w-md rounded-2xl border border-vitta-mono bg-white p-6"
            onClick={(event) => event.stopPropagation()}
          >
            <div className="flex items-center justify-between gap-4">
              <h2
                id="profile-modal-title"
                className="text-lg font-semibold leading-[1.25] tracking-[-0.01em] text-vitta-ink"
              >
                Editar perfil e foto
              </h2>
              <button
                type="button"
                onClick={closeProfileModal}
                aria-label="Fechar modal"
                className="rounded-lg p-1.5 text-vitta-ink/60 transition-colors hover:bg-vitta-paper hover:text-vitta-ink"
              >
                <X size={16} strokeWidth={1.5} />
              </button>
            </div>

            <form onSubmit={handleSaveProfile} className="mt-5 space-y-5">
              <div className="flex items-center gap-4">
                <div
                  className={`flex h-16 w-16 shrink-0 items-center justify-center overflow-hidden rounded-full border bg-vitta-paper font-mono text-base font-semibold text-vitta-ink ${avatarBorderClass}`}
                >
                  {draftAvatarPreview ? (
                    // eslint-disable-next-line @next/next/no-img-element
                    <img
                      src={draftAvatarPreview}
                      alt={draftName}
                      className="h-full w-full object-cover"
                    />
                  ) : (
                    getInitials(draftName)
                  )}
                </div>

                <div className="flex flex-wrap items-center gap-2">
                  <input
                    ref={fileInputRef}
                    type="file"
                    accept="image/jpeg,image/png,image/webp"
                    onChange={handleFileChange}
                    className="sr-only"
                    id="avatar-upload-input"
                  />
                  <label
                    htmlFor="avatar-upload-input"
                    className="inline-flex cursor-pointer items-center gap-2 rounded-xl border border-vitta-mono bg-white px-3 py-2 text-sm font-medium text-vitta-ink transition-colors hover:border-vitta-ink/40"
                  >
                    <Camera size={16} strokeWidth={1.5} />
                    Alterar foto
                  </label>
                  {draftAvatarPreview ? (
                    <button
                      type="button"
                      onClick={handleRemoveAvatar}
                      className="inline-flex items-center gap-1.5 rounded-xl px-3 py-2 text-sm font-medium text-vitta-ink/70 transition-colors hover:bg-vitta-paper hover:text-vitta-ink"
                    >
                      <Trash2 size={16} strokeWidth={1.5} />
                      Remover
                    </button>
                  ) : null}
                  <p className="w-full text-xs text-vitta-ink/55">
                    JPG, PNG ou WebP até 15 MB
                  </p>
                </div>
              </div>

              {feedback ? (
                <div
                  role="alert"
                  className="text-pretty rounded-xl border border-vitta-orange/40 bg-vitta-orange/10 px-3.5 py-2.5 text-sm leading-[1.5] text-vitta-ink"
                >
                  {feedback.text}
                </div>
              ) : null}

              <div className="space-y-1.5">
                <label
                  htmlFor="profile-fullname"
                  className="block text-sm font-medium text-vitta-ink"
                >
                  Nome completo
                </label>
                <input
                  id="profile-fullname"
                  type="text"
                  value={draftName}
                  onChange={(event) => setDraftName(event.target.value)}
                  className="w-full rounded-xl border border-vitta-mono bg-white px-3.5 py-2.5 text-base text-vitta-ink outline-none transition-colors focus:border-vitta-ink sm:text-sm"
                />
              </div>

              <div className="space-y-1.5">
                <label
                  htmlFor="profile-handle"
                  className="block text-sm font-medium text-vitta-ink"
                >
                  Handle
                </label>
                <input
                  id="profile-handle"
                  type="text"
                  value={draftHandle}
                  onChange={(event) => setDraftHandle(event.target.value)}
                  placeholder="ex.: marina_souza"
                  className="w-full rounded-xl border border-vitta-mono bg-white px-3.5 py-2.5 font-mono text-base text-vitta-ink outline-none transition-colors placeholder:text-vitta-ink/40 focus:border-vitta-ink sm:text-sm"
                />
              </div>

              <div className="flex items-center justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={closeProfileModal}
                  className="rounded-xl px-4 py-2 text-sm font-medium text-vitta-ink/70 transition-colors hover:bg-vitta-paper hover:text-vitta-ink"
                >
                  Cancelar
                </button>
                <button
                  type="submit"
                  disabled={saving}
                  className="rounded-xl bg-vitta-ink px-4 py-2 text-sm font-medium text-vitta-paper transition-opacity hover:opacity-90 disabled:opacity-60"
                >
                  {saving ? "Salvando…" : "Salvar alterações"}
                </button>
              </div>
            </form>
          </div>
        </div>
      ) : null}
    </div>
  );
}
