import Image from "next/image";
import Link from "next/link";

const SEAL_SPOKES = [
  { angle: 0, length: 68 },
  { angle: 30, length: 92 },
  { angle: 60, length: 56 },
  { angle: 90, length: 100 },
  { angle: 120, length: 78 },
  { angle: 150, length: 64 },
  { angle: 180, length: 96 },
  { angle: 210, length: 52 },
  { angle: 240, length: 88 },
  { angle: 270, length: 74 },
  { angle: 300, length: 98 },
  { angle: 330, length: 60 },
];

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
              className="text-vitta-paper/80 transition-colors hover:text-vitta-paper"
            >
              Entrar
            </Link>
            <Link
              href="/cadastro"
              className="rounded-full bg-vitta-orange px-4 py-2 font-semibold text-vitta-ink transition-opacity hover:opacity-90"
            >
              Criar conta
            </Link>
            <a
              href="https://github.com/arthurhmarinho/vitta"
              target="_blank"
              rel="noreferrer"
              className="hidden font-mono text-xs text-vitta-mono transition-colors hover:text-vitta-paper sm:inline"
            >
              GitHub
            </a>
          </nav>
        </header>

        <main className="flex flex-1 flex-col justify-center gap-14 py-14 md:py-20">
          <section className="grid items-center gap-10 md:grid-cols-[1.25fr_0.75fr]">
            <div className="space-y-6">
              <h1 className="text-5xl font-bold leading-[0.98] tracking-tight sm:text-6xl lg:text-7xl">
                <span className="block text-vitta-paper">Treino é</span>
                <span className="block text-vitta-orange">código aberto.</span>
              </h1>

              <p className="max-w-lg text-base leading-relaxed text-vitta-mono sm:text-lg">
                Plataforma web para coaches e personais acompanharem a turma com dados reais, e
                caderno Android de progressão de carga série a série.
              </p>

              <div className="inline-flex max-w-full items-center overflow-x-auto rounded-2xl border border-vitta-mono/25 bg-black/30 px-4 py-3 font-mono text-xs text-vitta-volt sm:text-sm">
                <code>git clone https://github.com/arthurhmarinho/vitta</code>
              </div>
            </div>

            <div className="flex justify-center md:justify-end" aria-hidden="true">
              <svg
                viewBox="0 0 260 260"
                className="h-56 w-56 sm:h-64 sm:w-64"
              >
                <circle
                  cx="130"
                  cy="130"
                  r="116"
                  fill="none"
                  stroke="#D9D3C8"
                  strokeOpacity="0.2"
                  strokeWidth="1.5"
                />
                {SEAL_SPOKES.map((spoke) => {
                  const rad = (spoke.angle * Math.PI) / 180;
                  const x1 = 130 + Math.cos(rad) * 26;
                  const y1 = 130 + Math.sin(rad) * 26;
                  const x2 = 130 + Math.cos(rad) * (26 + spoke.length * 0.78);
                  const y2 = 130 + Math.sin(rad) * (26 + spoke.length * 0.78);
                  return (
                    <line
                      key={spoke.angle}
                      x1={x1}
                      y1={y1}
                      x2={x2}
                      y2={y2}
                      stroke="#D7FF3E"
                      strokeWidth="8"
                      strokeLinecap="round"
                    />
                  );
                })}
                <circle cx="130" cy="130" r="18" fill="#FF4D1F" />
              </svg>
            </div>
          </section>

          <section className="grid gap-5 md:grid-cols-3">
            <Link
              href="/login"
              className="group flex flex-col justify-between gap-10 rounded-3xl bg-vitta-volt p-7 text-vitta-ink transition-transform hover:-translate-y-0.5"
            >
              <div className="space-y-2">
                <p className="font-mono text-xs font-medium">coach</p>
                <h2 className="text-2xl font-bold tracking-tight">Para coaches</h2>
                <p className="text-sm leading-relaxed text-vitta-ink/80">
                  Visão rápida da turma, montagem de treinos e leitura clara de Carga × PSE médio.
                </p>
              </div>
              <span className="font-mono text-sm font-semibold">→ abrir o painel</span>
            </Link>

            <Link
              href="/cadastro"
              className="group flex flex-col justify-between gap-10 rounded-3xl bg-vitta-blue p-7 text-vitta-paper transition-transform hover:-translate-y-0.5"
            >
              <div className="space-y-2">
                <p className="font-mono text-xs font-medium text-vitta-paper/80">aluno</p>
                <h2 className="text-2xl font-bold tracking-tight">Para alunos</h2>
                <p className="text-sm leading-relaxed text-vitta-paper/85">
                  Caderno de progressão feito para usar entre séries, com carga, reps, PSE e notas.
                </p>
              </div>
              <span className="font-mono text-sm font-semibold">→ começar</span>
            </Link>

            <a
              href="https://github.com/arthurhmarinho/vitta"
              target="_blank"
              rel="noreferrer"
              className="group flex flex-col justify-between gap-10 rounded-3xl bg-vitta-paper p-7 text-vitta-ink transition-transform hover:-translate-y-0.5"
            >
              <div className="space-y-2">
                <p className="font-mono text-xs font-medium text-vitta-ink/60">mit</p>
                <h2 className="text-2xl font-bold tracking-tight">Para devs</h2>
                <p className="text-sm leading-relaxed text-vitta-ink/80">
                  Código aberto, migrações SQL versionadas, RLS estrita e API REST tipada com Zod.
                </p>
              </div>
              <span className="font-mono text-sm font-semibold">→ GitHub</span>
            </a>
          </section>
        </main>
      </div>
    </div>
  );
}
