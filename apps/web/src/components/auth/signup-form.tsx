"use client";

import { useState, type FormEvent } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { signupSchema } from "@/lib/schemas/auth";
import { createClient } from "@/lib/supabase/client";
import type { UserRole } from "@/lib/supabase/types";

export function SignupForm() {
  const router = useRouter();
  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [role, setRole] = useState<UserRole>("student");
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setErrorMessage(null);
    setSuccessMessage(null);

    const parsed = signupSchema.safeParse({ fullName, email, password, role });
    if (!parsed.success) {
      setErrorMessage(parsed.error.issues[0]?.message ?? "Verifique os dados informados.");
      return;
    }

    setIsSubmitting(true);
    try {
      const supabase = createClient();
      const { data, error } = await supabase.auth.signUp({
        email: parsed.data.email,
        password: parsed.data.password,
        options: {
          emailRedirectTo: `${window.location.origin}/auth/callback`,
          data: {
            full_name: parsed.data.fullName,
            role: parsed.data.role,
          },
        },
      });

      if (error) {
        setErrorMessage(
          error.message.toLowerCase().includes("already registered")
            ? "Este e-mail já está cadastrado."
            : "Não foi possível criar a conta. Tente novamente."
        );
        return;
      }

      if (data.session) {
        router.push("/app");
        router.refresh();
        return;
      }

      setSuccessMessage(
        "Conta criada. Enviamos um link de confirmação para o seu e-mail antes do primeiro acesso."
      );
    } catch {
      setErrorMessage("Falha de conexão com o serviço de autenticação.");
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-5" noValidate>
      {errorMessage ? (
        <div
          role="alert"
          className="text-pretty rounded-xl border border-vitta-orange/40 bg-vitta-orange/10 px-4 py-3 text-sm leading-[1.5] text-vitta-ink"
        >
          {errorMessage}
        </div>
      ) : null}

      {successMessage ? (
        <div
          role="status"
          className="text-pretty rounded-xl border border-vitta-blue/30 bg-vitta-blue/10 px-4 py-3 text-sm leading-[1.5] text-vitta-ink"
        >
          {successMessage}
        </div>
      ) : null}

      <fieldset className="space-y-2">
        <legend className="text-sm font-medium text-vitta-ink">Como você vai usar o Vitta?</legend>
        <div className="grid grid-cols-2 gap-3">
          <button
            type="button"
            onClick={() => setRole("coach")}
            aria-pressed={role === "coach"}
            className={`rounded-xl border px-3 py-3 text-left text-sm transition-colors ${
              role === "coach"
                ? "border-vitta-blue bg-vitta-blue text-vitta-paper"
                : "border-vitta-mono bg-white text-vitta-ink hover:border-vitta-ink"
            }`}
          >
            <span className="block font-semibold">Sou Coach</span>
            <span
              className={`block font-mono text-xs ${
                role === "coach" ? "text-vitta-paper/80" : "text-vitta-ink/60"
              }`}
            >
              Personal / turma
            </span>
          </button>

          <button
            type="button"
            onClick={() => setRole("student")}
            aria-pressed={role === "student"}
            className={`rounded-xl border px-3 py-3 text-left text-sm transition-colors ${
              role === "student"
                ? "border-vitta-orange bg-vitta-orange text-vitta-ink"
                : "border-vitta-mono bg-white text-vitta-ink hover:border-vitta-ink"
            }`}
          >
            <span className="block font-semibold">Sou Aluno</span>
            <span
              className={`block font-mono text-xs ${
                role === "student" ? "text-vitta-ink/80" : "text-vitta-ink/60"
              }`}
            >
              Caderno de treino
            </span>
          </button>
        </div>
      </fieldset>

      <div className="space-y-1.5">
        <label htmlFor="fullName" className="block text-sm font-medium text-vitta-ink">
          Nome completo
        </label>
        <input
          id="fullName"
          name="fullName"
          type="text"
          autoComplete="name"
          required
          value={fullName}
          onChange={(event) => setFullName(event.target.value)}
          placeholder="Seu nome"
          className="w-full rounded-xl border border-vitta-mono bg-white px-4 py-3 text-base text-vitta-ink outline-none transition-colors placeholder:text-vitta-ink/40 focus:border-vitta-ink sm:text-sm"
        />
      </div>

      <div className="space-y-1.5">
        <label htmlFor="email" className="block text-sm font-medium text-vitta-ink">
          E-mail
        </label>
        <input
          id="email"
          name="email"
          type="email"
          autoComplete="email"
          required
          value={email}
          onChange={(event) => setEmail(event.target.value)}
          placeholder="voce@exemplo.com"
          className="w-full rounded-xl border border-vitta-mono bg-white px-4 py-3 text-base text-vitta-ink outline-none transition-colors placeholder:text-vitta-ink/40 focus:border-vitta-ink sm:text-sm"
        />
      </div>

      <div className="space-y-1.5">
        <label htmlFor="password" className="block text-sm font-medium text-vitta-ink">
          Senha
        </label>
        <input
          id="password"
          name="password"
          type="password"
          autoComplete="new-password"
          required
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          placeholder="Mínimo de 6 caracteres"
          className="w-full rounded-xl border border-vitta-mono bg-white px-4 py-3 text-base text-vitta-ink outline-none transition-colors placeholder:text-vitta-ink/40 focus:border-vitta-ink sm:text-sm"
        />
      </div>

      <button
        type="submit"
        disabled={isSubmitting}
        className="w-full rounded-xl bg-vitta-ink px-4 py-3 text-sm font-semibold text-vitta-paper transition-opacity hover:opacity-90 disabled:cursor-not-allowed disabled:opacity-60"
      >
        {isSubmitting ? "Criando conta…" : "Criar conta"}
      </button>

      <p className="text-center text-sm leading-[1.5] text-vitta-ink/70">
        Já tem conta?{" "}
        <Link
          href="/login"
          className="font-semibold text-vitta-orange underline-offset-4 hover:underline"
        >
          Entrar
        </Link>
      </p>
    </form>
  );
}
