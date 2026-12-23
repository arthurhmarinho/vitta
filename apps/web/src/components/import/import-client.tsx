"use client";

import Link from "next/link";
import { useState } from "react";
import { ArrowLeft } from "lucide-react";
import { buildImportRequest, type ExerciseDecision } from "@/lib/import/build-request";
import type { ImportPreview, PreviewExercise } from "@/lib/import/types";
import { MUSCLE_GROUPS } from "@/lib/schemas/import";

type ImportClientProps = {
  /** Só quando o coach importa para um aluno. */
  student?: { id: string; name: string };
};

const EXAMPLE = "12/11 - Treino A\nSupino reto 3x10 40kg PSE 8\nLeg press 180kg PSE 9";
const CARD = "rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] p-5";
const FIELD =
  "rounded-md border border-[var(--app-border)] bg-[var(--app-bg)] px-2.5 py-1.5 text-sm focus:border-vitta-blue focus:outline-none";
const PRIMARY =
  "inline-flex min-h-9 items-center justify-center rounded-md bg-vitta-blue px-4 text-xs font-medium text-white transition-opacity hover:opacity-90 disabled:opacity-60";
const SECONDARY =
  "inline-flex min-h-9 items-center justify-center rounded-md border border-[var(--app-border)] px-4 text-xs font-medium hover:bg-[var(--app-surface-muted)] disabled:opacity-60";

const formatDate = (iso: string) => iso.split("-").reverse().join("/");
const plural = (count: number) => (count === 1 ? "1 treino" : `${count} treinos`);

async function api<T>(url: string, method: string, body?: unknown): Promise<T> {
  let res: Response;
  try {
    res = await fetch(url, {
      method,
      headers: { "Content-Type": "application/json" },
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new Error("Sem conexão. Tente de novo.");
  }
  const json = await res.json().catch(() => null);
  if (!res.ok || !json?.ok) {
    throw new Error(json?.error?.message ?? "Algo deu errado. Tente de novo.");
  }
  return json.data as T;
}

export function ImportClient({ student }: ImportClientProps) {
  const [text, setText] = useState("");
  const [preview, setPreview] = useState<ImportPreview | null>(null);
  const [selected, setSelected] = useState<Set<string>>(new Set());
  // Por chave do exercício: sobrevive a "Analisar de novo".
  const [decisions, setDecisions] = useState<Record<string, ExerciseDecision>>({});
  const [result, setResult] = useState<{ importId: string; imported: number } | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  async function run(action: () => Promise<void>) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await action();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Algo deu errado.");
    } finally {
      setBusy(false);
    }
  }

  const analyze = () =>
    run(async () => {
      const data = await api<ImportPreview>("/api/v1/import/preview", "POST", {
        text,
        ...(student ? { student_id: student.id } : {}),
      });
      setPreview(data);
      setSelected(new Set(data.sessions.filter((s) => !s.duplicate).map((s) => s.id)));
    });

  const request = preview ? buildImportRequest(preview, selected, decisions, student?.id) : null;

  const save = () =>
    run(async () => {
      const data = await api<{ import_id: string; imported: number }>("/api/v1/import", "POST", request!.body);
      setResult({ importId: data.import_id, imported: data.imported });
    });

  const undo = () => {
    if (!window.confirm("Desfazer a importação? Os treinos importados serão apagados.")) return;
    run(async () => {
      await api(`/api/v1/import/${result!.importId}`, "DELETE");
      setResult(null);
      setPreview(null);
      setNotice("Importação desfeita. O texto continua aqui.");
    });
  };

  const back = student ? `/app/alunos/${student.id}` : "/app/progresso";

  function decide(key: string, value: string, rawName: string) {
    setDecisions((current) => {
      const next = { ...current };
      if (value === "") delete next[key];
      else if (value === "ignore") next[key] = { type: "ignore" };
      else if (value === "new") {
        next[key] = { type: "new", id: crypto.randomUUID(), name: rawName, muscle_group: "" };
      } else next[key] = { type: "existing", exercise_id: value };
      return next;
    });
  }

  function exerciseRow(item: PreviewExercise) {
    const decision = decisions[item.key];
    const value = !decision
      ? (item.match_id ?? "")
      : decision.type === "existing"
        ? decision.exercise_id
        : decision.type;
    const byId = new Map(preview!.catalog.map((c) => [c.id, c]));
    const groups = Array.from(new Set(preview!.catalog.map((c) => c.muscle_group))).sort((a, b) =>
      a.localeCompare(b, "pt-BR")
    );

    return (
      <li key={item.key} className="space-y-2 py-3 first:pt-0 last:pb-0">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="text-sm font-medium">{item.raw_name} →</span>
          <select
            aria-label={`Exercício para ${item.raw_name}`}
            value={value}
            onChange={(event) => decide(item.key, event.target.value, item.raw_name)}
            className={`${FIELD} max-w-full`}
          >
            <option value="">Escolha…</option>
            <option value="new">Criar novo</option>
            <option value="ignore">Ignorar</option>
            {item.suggestion_ids.length > 0 ? (
              <optgroup label="Sugestões">
                {item.suggestion_ids.map((id) => (
                  <option key={id} value={id}>
                    {byId.get(id)?.name}
                  </option>
                ))}
              </optgroup>
            ) : null}
            {groups.map((group) => (
              <optgroup key={group} label={group}>
                {preview!.catalog
                  .filter((c) => c.muscle_group === group && !item.suggestion_ids.includes(c.id))
                  .map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.name}
                    </option>
                  ))}
              </optgroup>
            ))}
          </select>
        </div>
        {decision?.type === "new" ? (
          <div className="flex flex-wrap gap-2">
            <input
              aria-label="Nome do novo exercício"
              value={decision.name}
              maxLength={120}
              onChange={(event) =>
                setDecisions((c) => ({ ...c, [item.key]: { ...decision, name: event.target.value } }))
              }
              className={`${FIELD} min-w-0 flex-1`}
            />
            <select
              aria-label="Grupo muscular"
              value={decision.muscle_group}
              onChange={(event) =>
                setDecisions((c) => ({ ...c, [item.key]: { ...decision, muscle_group: event.target.value } }))
              }
              className={FIELD}
            >
              <option value="">Grupo muscular…</option>
              {MUSCLE_GROUPS.map((group) => (
                <option key={group}>{group}</option>
              ))}
            </select>
          </div>
        ) : null}
      </li>
    );
  }

  const header = (
    <div className="space-y-1">
      <Link href={back} className="inline-flex items-center gap-1 text-xs text-[var(--app-fg-muted)] hover:text-[var(--app-fg)]">
        <ArrowLeft className="h-3.5 w-3.5" />
        Voltar ao progresso
      </Link>
      <h1 className="text-xl font-semibold leading-[1.25] tracking-[-0.015em]">Importar treinos</h1>
      {student ? (
        <p className="text-sm">
          Para <strong className="rounded bg-vitta-blue px-1.5 py-0.5 text-white">{student.name}</strong>
        </p>
      ) : null}
    </div>
  );

  const messages = (
    <div aria-live="polite">
      {error ? <p className="text-sm text-red-600 dark:text-red-400">{error}</p> : null}
      {notice ? <p className="text-sm text-[var(--app-fg-muted)]">{notice}</p> : null}
    </div>
  );

  if (result) {
    return (
      <div className="space-y-6">
        {header}
        <section className={`${CARD} space-y-4`}>
          <p className="text-sm font-semibold">
            {result.imported === 1 ? "1 treino importado" : `${result.imported} treinos importados`}
          </p>
          <div className="flex flex-wrap gap-2">
            <Link href={`${back}?weeks=520`} className={PRIMARY}>
              Ver progresso
            </Link>
            <button type="button" onClick={undo} disabled={busy} className={SECONDARY}>
              Desfazer importação
            </button>
          </div>
          {messages}
        </section>
      </div>
    );
  }

  const unknown = preview?.exercises.filter((item) => !item.match_id) ?? [];
  const known = preview?.exercises.filter((item) => item.match_id) ?? [];
  return (
    <div className="space-y-6">
      {header}

      <section className={`${CARD} space-y-3`}>
        <label className="block text-xs text-[var(--app-fg-muted)]" htmlFor="import-text">
          Cole as mensagens do WhatsApp com os treinos
        </label>
        <textarea
          id="import-text"
          value={text}
          maxLength={100_000}
          onChange={(event) => setText(event.target.value)}
          rows={preview ? 6 : 12}
          placeholder={EXAMPLE}
          className={`${FIELD} w-full font-mono`}
        />
        <button type="button" onClick={analyze} disabled={busy || !text.trim()} className={preview ? SECONDARY : PRIMARY}>
          {busy && !preview ? "Analisando..." : preview ? "Analisar de novo" : "Analisar"}
        </button>
        {preview ? null : messages}
      </section>

      {preview && request ? (
        <>
          {unknown.length > 0 ? (
            <section className={CARD}>
              <h2 className="mb-3 text-sm font-semibold">Exercícios para conferir</h2>
              <ul className="divide-y divide-[var(--app-border)]">{unknown.map(exerciseRow)}</ul>
            </section>
          ) : null}

          {known.length > 0 ? (
            <details className={CARD}>
              <summary className="cursor-pointer text-sm font-semibold">Reconhecidos ({known.length})</summary>
              <ul className="mt-3 divide-y divide-[var(--app-border)]">
                {known.map(exerciseRow)}
              </ul>
            </details>
          ) : null}

          {preview.issues.length > 0 ? (
            <section className={`${CARD} border-l-2 border-l-vitta-orange`}>
              <h2 className="text-sm font-semibold">Avisos</h2>
              <p className="mt-1 text-xs text-[var(--app-fg-muted)]">Para corrigir, edite o texto e analise de novo.</p>
              <ul className="mt-3 space-y-2 text-xs">
                {preview.issues.map((issue, index) => (
                  <li key={index}>
                    <span className="font-mono text-[var(--app-fg-muted)]">linha {issue.line}</span> · {issue.text}
                    <br />
                    {issue.reason}
                  </li>
                ))}
              </ul>
            </section>
          ) : null}

          <section className={CARD}>
            <h2 className="text-sm font-semibold">Treinos</h2>
            {preview.sessions.length === 0 ? (
              <p className="mt-2 text-xs text-[var(--app-fg-muted)]">
                Nenhum treino encontrado. Confira se o texto tem a data antes de cada treino.
              </p>
            ) : null}
            <ul className="mt-3 divide-y divide-[var(--app-border)]">
              {preview.sessions.map((session) => (
                <li key={session.id} className="py-3 first:pt-0 last:pb-0">
                  <label className="flex cursor-pointer items-start gap-3">
                    <input
                      type="checkbox"
                      checked={selected.has(session.id)}
                      onChange={(event) =>
                        setSelected((current) => {
                          const next = new Set(current);
                          if (event.target.checked) next.add(session.id);
                          else next.delete(session.id);
                          return next;
                        })
                      }
                      className="mt-1 h-4 w-4 accent-vitta-blue"
                    />
                    <span className="min-w-0 text-xs">
                      <span className="block text-sm font-medium">
                        {formatDate(session.date)} · {session.title}
                        {session.sender ? ` · ${session.sender}` : ""}
                      </span>
                      {session.duplicate ? (
                        <span className="block font-medium">Já existe treino neste dia</span>
                      ) : null}
                      {session.exercises.map((exercise, index) => (
                        <span key={index} className="block text-[var(--app-fg-muted)]">
                          {exercise.raw_name}:{" "}
                          {exercise.sets
                            .map((set) => `${set.load_kg}kg×${set.reps || "—"}${set.rpe ? ` PSE ${set.rpe}` : ""}`)
                            .join(" · ")}
                        </span>
                      ))}
                    </span>
                  </label>
                </li>
              ))}
            </ul>
          </section>

          <div className="space-y-2">
            {request.missing.length > 0 ? (
              <p className="text-xs">Falta decidir: {request.missing.join(", ")}.</p>
            ) : null}
            <button
              type="button"
              onClick={save}
              disabled={busy || request.missing.length > 0 || request.body.sessions.length === 0}
              className={PRIMARY}
            >
              Importar {plural(request.body.sessions.length)}
            </button>
            {messages}
          </div>
        </>
      ) : null}
    </div>
  );
}
