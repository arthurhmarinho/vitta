"use client";

import { useState, type FormEvent } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { loginSchema } from "@/lib/schemas/auth";
import { createClient } from "@/lib/supabase/client";

type LoginFormProps = {
  callbackError?: boolean;
};

export function LoginForm({ callbackError = false }: LoginFormProps) {
  const router = useRouter();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [errorMessage, setErrorMessage] = useState<string | null>(
    callbackError
      ? "Não foi possível confirmar seu acesso. Tente entrar novamente."
      : null
  );
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setErrorMessage(null);

    const parsed = loginSchema.safeParse({ email, password });
    if (!parsed.success) {
      setErrorMessage(parsed.error.issues[0]?.message ?? "Verifique os dados informados.");
      return;
    }

    setIsSubmitting(true);
    try {
      const supabase = createClient();
      const { error } = await supabase.auth.signInWithPassword({
        email: parsed.data.email,
        password: parsed.data.password,
      });

      if (error) {
        if (error.message.toLowerCase().includes("email not confirmed")) {
          setErrorMessage(
            "Seu e-mail ainda não foi confirmado. Verifique sua caixa de entrada antes de entrar."
          );
        } else {
          setErrorMessage("E-mail ou senha inválidos.");
        }
        return;
      }

      router.push("/app");
      router.refresh();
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
          autoComplete="current-password"
          required
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          placeholder="••••••"
          className="w-full rounded-xl border border-vitta-mono bg-white px-4 py-3 text-base text-vitta-ink outline-none transition-colors placeholder:text-vitta-ink/40 focus:border-vitta-ink sm:text-sm"
        />
      </div>

      <button
        type="submit"
        disabled={isSubmitting}
        className="w-full rounded-xl bg-vitta-ink px-4 py-3 text-sm font-semibold text-vitta-paper transition-opacity hover:opacity-90 disabled:cursor-not-allowed disabled:opacity-60"
      >
        {isSubmitting ? "Entrando…" : "Entrar"}
      </button>

      <p className="text-center text-sm leading-[1.5] text-vitta-ink/70">
        Ainda não tem conta?{" "}
        <Link
          href="/cadastro"
          className="font-semibold text-vitta-orange underline-offset-4 hover:underline"
        >
          Criar conta
        </Link>
      </p>
    </form>
  );
}
