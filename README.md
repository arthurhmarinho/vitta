<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="./assets/brand/vitta-nome-fundo-escuro.svg" />
    <source media="(prefers-color-scheme: light)" srcset="./assets/brand/vitta-nome-fundo-claro.svg" />
    <img alt="vitta" src="./assets/brand/vitta-nome-fundo-claro.svg" width="320" />
  </picture>
</p>

<h3 align="center">Treino é código aberto.</h3>

<p align="center">
  Acompanhamento de treino feito em público — plataforma web para coaches/personais e aplicativo Android para progressão de carga série a série.
</p>

<p align="center">
  <a href="./LICENSE"><img src="https://img.shields.io/badge/license-MIT-14110F?style=flat-square" alt="Licença MIT" /></a>
  <img src="https://img.shields.io/badge/status-MVP%20completo-D7FF3E?style=flat-square&labelColor=14110F" alt="Status: MVP completo" />
  <img src="https://img.shields.io/badge/web-Next.js%20%2B%20Tailwind-2B3BFF?style=flat-square" alt="Web: Next.js + Tailwind" />
  <img src="https://img.shields.io/badge/mobile-Kotlin%20%2B%20Compose-D7FF3E?style=flat-square&labelColor=14110F" alt="Mobile: Kotlin + Compose" />
  <img src="https://img.shields.io/badge/db-Supabase-14110F?style=flat-square" alt="Banco: Supabase" />
</p>

---

## Sobre o Vitta

> *Os dois **t** dividem a mesma barra, como coach e aluno: cada um segura um lado.*

O **Vitta** nasceu para resolver o acompanhamento real de musculação sem planilhas quebradas nem apps cheios de ruído:

- **Para alunos (App Android):** caderno de progressão de treino feito para usar entre séries. Registra carga, repetições, percepção subjetiva de esforço (**PSE 1–10**) e observações — funcionando mesmo sem sinal na academia. Ao concluir o treino, gera um **selo visual único** onde cada traço representa uma série e o comprimento representa a carga.
- **Para coaches e personais (Web + App Android):** visão rápida da turma (quem treinou, quem está parado, alertas de dor ou progressão), montagem e envio de treinos com metas de carga/PSE e recados, além de gráficos de evolução **Carga × PSE médio** para decidir o próximo passo com dados.
- **Para devs (Open Source):** código aberto sob licença MIT, estruturado em fases com foco em simplicidade, performance e qualidade.

---

## Arquitetura e Stack

| Camada | Tecnologia | Papel |
|---|---|---|
| **Web (Painel do Coach + Landing)** | TypeScript, React, Next.js (App Router), Tailwind CSS | Site público, painel de gestão da turma, montagem de treinos e gráficos de progressão |
| **Backend / API** | Next.js Route Handlers (Vercel Serverless) + Zod | API REST (`/api/v1/...`) consumida pelo app Android e pela Web, com validação de contratos |
| **Banco de Dados & Auth** | Supabase (PostgreSQL + Auth + RLS) | Persistência relacional, autenticação JWT unificada e isolamento de dados via Row Level Security |
| **App Mobile (Aluno + Coach)** | Kotlin, Jetpack Compose, Material 3 | App Android nativo (distribuição inicial via `.apk`), offline-first com Room + WorkManager + Retrofit |
| **Hospedagem** | Vercel + Supabase | Zero servidor sempre ligado no MVP, escalável conforme a base cresce |

---

## Estrutura Planejada do Repositório

```text
vitta/
├── apps/
│   ├── web/          # Site público, painel web do coach e API serverless (/api/v1/*)
│   └── android/      # Aplicativo Android em Kotlin + Jetpack Compose (aluno e coach)
├── supabase/
│   └── migrations/   # Migrações SQL e políticas de RLS versionadas
├── assets/
│   └── brand/        # SVGs oficiais da identidade visual
├── LICENSE
└── README.md
```

---

## Identidade Visual

Os ativos oficiais em SVG ficam em [`assets/brand/`](./assets/brand/).

| Cor | Hex | Uso |
|---|---|---|
| Laranja Vitta | `#FF4D1F` | Marca principal, ações primárias e alertas |
| Tinta | `#14110F` | Tipografia principal, superfícies escuras |
| Papel | `#F4EFE6` | Fundo claro principal |
| Azul Coach | `#2B3BFF` | Contexto do coach, telas de conclusão |
| Lima Volt | `#D7FF3E` | Destaques, metas, selo generativo e dev build |

<p align="center">
  <img src="./assets/brand/vitta-icone-padrao.svg" alt="Ícone padrão" width="72" />&nbsp;&nbsp;
  <img src="./assets/brand/vitta-icone-escuro.svg" alt="Ícone escuro" width="72" />&nbsp;&nbsp;
  <img src="./assets/brand/vitta-icone-coach.svg" alt="Ícone coach" width="72" />&nbsp;&nbsp;
  <img src="./assets/brand/vitta-icone-dev.svg" alt="Ícone dev" width="72" />&nbsp;&nbsp;
  <img src="./assets/brand/vitta-icone-monocromatico.svg" alt="Ícone monocromático" width="72" />&nbsp;&nbsp;
  <img src="./assets/brand/vitta-icone-redondo.svg" alt="Ícone redondo" width="72" />
</p>

---

## Demo & Produção

- **Web & API:** [https://vittatreino.vercel.app](https://vittatreino.vercel.app)

## Rodando localmente

### Web & API (`apps/web`)

```bash
cd apps/web
corepack pnpm install
corepack pnpm dev
```

Verificações:

```bash
corepack pnpm typecheck && corepack pnpm lint && corepack pnpm test && corepack pnpm build
```

### App Android (`apps/android`)

```bash
cd apps/android
ANDROID_HOME=/path/to/Android/Sdk ./gradlew testDebugUnitTest assembleDebug
```

O APK de debug é gerado em `apps/android/app/build/outputs/apk/debug/app-debug.apk`.

---

## Roadmap (Fases)

- [x] **Fase 0 — Fundação:** banco Supabase (schema + RLS), autenticação (coach/aluno) e setup base do projeto web (`apps/web`) com deploy na Vercel.
- [x] **Fase 1 — Núcleo Coach + API:** API REST `/api/v1/*`, cadastro de alunos, biblioteca de exercícios e montagem/envio de treinos no painel web.
- [x] **Fase 2 — App Android (MVP Aluno):** login, treino do dia, registro série a série (carga, reps, PSE, notas), persistência offline-first e geração do primeiro `.apk`.
- [x] **Fase 3 — Progresso e Selo Generativo:** histórico por exercício (caderno), gráfico Carga × PSE no painel do coach, tela de evolução do aluno e selo único compartilhável.
- [x] **Fase 4 — Modo Coach no Mobile & Polimento:** sinais reais da turma (`dor` / `parado` / `em dia`), visão "Sua turma", convites, progresso do aluno e montagem rápida de treino no Android, landing page pública e documentação atualizada.

---

## Licença

Distribuído sob a licença [MIT](./LICENSE).
