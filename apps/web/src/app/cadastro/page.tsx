import Image from "next/image";
import Link from "next/link";
import { SignupForm } from "@/components/auth/signup-form";

export default function SignupPage() {
  return (
    <div className="flex min-h-screen flex-col items-center justify-center bg-vitta-paper px-6 py-12">
      <div className="w-full max-w-md space-y-8">
        <div className="flex flex-col items-center gap-3 text-center">
          <Link href="/" aria-label="Vitta — voltar para início">
            <Image
              src="/brand/vitta-nome-fundo-claro.svg"
              alt="vitta"
              width={128}
              height={36}
              priority
              className="h-9 w-auto"
            />
          </Link>
          <p className="font-mono text-xs text-vitta-ink/60">crie sua conta gratuita</p>
        </div>

        <div className="rounded-3xl border border-vitta-mono bg-white p-8">
          <h1 className="mb-6 text-2xl font-bold tracking-tight text-vitta-ink">Cadastro</h1>
          <SignupForm />
        </div>
      </div>
    </div>
  );
}
