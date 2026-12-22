import Image from "next/image";
import Link from "next/link";
import { ArrowRight } from "lucide-react";

const SEAL_SPOKE_COUNT = 36;
const SEAL_LENGTHS = [
  58, 76, 62, 88, 70, 96, 54, 82, 66, 94, 74, 60,
  92, 68, 86, 56, 78, 98, 64, 84, 72, 90, 62, 80,
  96, 66, 88, 54, 74, 92, 60, 82, 68, 94, 72, 64,
];

const SEAL_SPOKES = Array.from({ length: SEAL_SPOKE_COUNT }, (_, index) => ({
  angle: index * (360 / SEAL_SPOKE_COUNT),
  length: SEAL_LENGTHS[index % SEAL_LENGTHS.length],
}));

export default function LandingPage() {
  return (
    <div className="min-h-screen bg-vitta-ink text-vitta-paper">
      <div className="mx-auto flex min-h-screen max-w-6xl flex-col px-6 py-8 md:px-10 md:py-10">
        <header className="flex items-center justify-between gap-6">
          <Link href="/" className="inline-flex items-center" aria-label="Vitta — início">
            <Image
              src="/brand/vitta-nome-fundo-escuro.svg"
              alt="vitta"
              width={116}
              height={32}
              priority
              className="h-8 w-auto"
            />
          </Link>

          <nav className="flex items-center gap-6 text-sm font-medium">
            <Link
              href="/login"
              className="whitespace-nowrap text-vitta-paper/80 transition-colors hover:text-vitta-paper"
            >
              Entrar
            </Link>
            <Link
              href="/cadastro"
              className="whitespace-nowrap rounded-xl bg-vitta-orange px-4 py-2 font-medium text-vitta-ink transition-opacity hover:opacity-90"
            >
              Criar conta
            </Link>
            <a
              href="https://github.com/arthurhmarinho/vitta"
              target="_blank"
              rel="noreferrer"
              className="hidden whitespace-nowrap font-mono text-xs text-vitta-mono transition-colors hover:text-vitta-paper sm:inline"
            >
              GitHub
            </a>
          </nav>
        </header>

        <main className="flex flex-1 flex-col justify-center gap-16 py-14 md:py-20">
          <section className="grid items-center gap-10 md:grid-cols-[1.25fr_0.75fr]">
            <div className="space-y-6">
              <h1 className="text-balance text-5xl font-bold leading-[1.06] tracking-[-0.02em] sm:text-6xl lg:text-7xl">
                <span className="block text-vitta-paper">Treino é</span>
                <span className="block text-vitta-orange">código aberto.</span>
              </h1>

              <p className="max-w-[54ch] text-pretty text-base leading-[1.55] text-vitta-mono sm:text-lg">
                Plataforma web para coaches e personais acompanharem a turma com dados reais, e
                caderno Android de progressão de carga série a série.
              </p>

              <div className="inline-flex max-w-full items-center overflow-x-auto rounded-xl border border-vitta-mono/25 bg-black/30 px-4 py-3 font-mono text-xs leading-[1.4] text-vitta-volt sm:text-sm">
                <code>git clone https://github.com/arthurhmarinho/vitta</code>
              </div>
            </div>

            <div className="flex justify-center md:justify-end" aria-hidden="true">
              <svg viewBox="0 0 260 260" className="h-60 w-60 sm:h-68 sm:w-68">
                {SEAL_SPOKES.map((spoke) => {
                  const rad = (spoke.angle * Math.PI) / 180;
                  const inner = 24;
                  const outer = inner + spoke.length * 0.96;
                  return (
                    <line
                      key={spoke.angle}
                      x1={130 + Math.cos(rad) * inner}
                      y1={130 + Math.sin(rad) * inner}
                      x2={130 + Math.cos(rad) * outer}
                      y2={130 + Math.sin(rad) * outer}
                      stroke="#D7FF3E"
                      strokeWidth="3.2"
                      strokeLinecap="round"
                    />
                  );
                })}
                <circle cx="130" cy="130" r="16" fill="#FF4D1F" />
              </svg>
            </div>
          </section>

          <section className="grid gap-5 md:grid-cols-3">
            <Link
              href="/preview/coach"
              className="group flex flex-col justify-between gap-10 rounded-2xl bg-vitta-volt p-6 text-vitta-ink transition-opacity hover:opacity-95"
            >
              <div className="space-y-2">
                <p className="font-mono text-xs font-medium text-vitta-ink/70">Coach</p>
                <h2 className="text-balance text-2xl font-semibold leading-[1.2] tracking-[-0.015em]">
                  Para coaches
                </h2>
                <p className="text-pretty text-sm leading-[1.5] text-vitta-ink/80">
                  Visão rápida da turma, montagem de treinos e leitura clara de Carga × PSE médio.
                </p>
              </div>
              <span className="inline-flex items-center gap-1.5 whitespace-nowrap font-mono text-sm font-medium">
                Abrir o painel
                <ArrowRight size={16} strokeWidth={1.5} />
              </span>
            </Link>

            <Link
              href="/preview/aluno"
              className="group flex flex-col justify-between gap-10 rounded-2xl bg-vitta-blue p-6 text-vitta-paper transition-opacity hover:opacity-95"
            >
              <div className="space-y-2">
                <p className="font-mono text-xs font-medium text-vitta-paper/80">Aluno</p>
                <h2 className="text-balance text-2xl font-semibold leading-[1.2] tracking-[-0.015em]">
                  Para alunos
                </h2>
                <p className="text-pretty text-sm leading-[1.5] text-vitta-paper/85">
                  Caderno de progressão feito para usar entre séries, com carga, reps, PSE e notas.
                </p>
              </div>
              <span className="inline-flex items-center gap-1.5 whitespace-nowrap font-mono text-sm font-medium">
                Ver preview
                <ArrowRight size={16} strokeWidth={1.5} />
              </span>
            </Link>

            <a
              href="https://github.com/arthurhmarinho/vitta"
              target="_blank"
              rel="noreferrer"
              className="group flex flex-col justify-between gap-10 rounded-2xl bg-vitta-paper p-6 text-vitta-ink transition-opacity hover:opacity-95"
            >
              <div className="space-y-2">
                <p className="font-mono text-xs font-medium text-vitta-ink/60">MIT</p>
                <h2 className="text-balance text-2xl font-semibold leading-[1.2] tracking-[-0.015em]">
                  Para devs
                </h2>
                <p className="text-pretty text-sm leading-[1.5] text-vitta-ink/80">
                  Código aberto, migrações SQL versionadas, RLS estrita e API REST tipada com Zod.
                </p>
              </div>
              <span className="inline-flex items-center gap-1.5 whitespace-nowrap font-mono text-sm font-medium">
                GitHub
                <ArrowRight size={16} strokeWidth={1.5} />
              </span>
            </a>
          </section>

          <section className="space-y-5 border-t border-vitta-mono/15 pt-12">
            <h2 className="text-sm font-semibold tracking-tight text-vitta-paper">
              Como funciona
            </h2>
            <div className="grid gap-4 md:grid-cols-3">
              <div className="rounded-xl border border-vitta-mono/15 bg-black/20 p-5">
                <p className="font-mono text-xs text-vitta-orange">01</p>
                <h3 className="mt-2 text-sm font-semibold text-vitta-paper">
                  Coach na Web ou celular
                </h3>
                <p className="mt-1.5 text-sm leading-[1.5] text-vitta-mono">
                  Gere um código de convite, monte o treino com metas de carga e PSE e acompanhe quem precisa de atenção.
                </p>
              </div>
              <div className="rounded-xl border border-vitta-mono/15 bg-black/20 p-5">
                <p className="font-mono text-xs text-vitta-volt">02</p>
                <h3 className="mt-2 text-sm font-semibold text-vitta-paper">
                  Aluno offline no Android
                </h3>
                <p className="mt-1.5 text-sm leading-[1.5] text-vitta-mono">
                  Registre carga, repetições, PSE 1–10 e alertas de dor entre séries mesmo sem sinal na academia.
                </p>
              </div>
              <div className="rounded-xl border border-vitta-mono/15 bg-black/20 p-5">
                <p className="font-mono text-xs text-vitta-blue">03</p>
                <h3 className="mt-2 text-sm font-semibold text-vitta-paper">
                  Evolução Carga × PSE + selo
                </h3>
                <p className="mt-1.5 text-sm leading-[1.5] text-vitta-mono">
                  Sincronização automática alimenta gráficos de progressão, caderno por exercício e um selo único ao concluir.
                </p>
              </div>
            </div>
          </section>
        </main>

        <footer className="flex flex-wrap items-center justify-between gap-4 border-t border-vitta-mono/15 pt-6 text-xs text-vitta-mono">
          <span>Vitta · Treino é código aberto.</span>
          <div className="flex items-center gap-4 font-mono">
            <a
              href="https://github.com/arthurhmarinho/vitta"
              target="_blank"
              rel="noreferrer"
              className="transition-colors hover:text-vitta-paper"
            >
              GitHub
            </a>
            <a
              href="https://github.com/arthurhmarinho/vitta/blob/main/LICENSE"
              target="_blank"
              rel="noreferrer"
              className="transition-colors hover:text-vitta-paper"
            >
              MIT License
            </a>
          </div>
        </footer>
      </div>
    </div>
  );
}
