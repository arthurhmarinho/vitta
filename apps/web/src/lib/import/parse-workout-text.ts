export type ParsedSet = { load_kg: number; reps: number; rpe: number | null; notes: string | null };
export type ParsedExercise = { raw_name: string; line: number; sets: ParsedSet[] };
export type ParsedSession = { date: string; title: string; sender: string | null; exercises: ParsedExercise[] };
export type ParseIssue = { line: number; text: string; reason: string };
export type ParseResult = { sessions: ParsedSession[]; issues: ParseIssue[] };

const DEFAULT_TITLE = "Treino importado";
const NUM = String.raw`\d{1,4}(?:[.,]\d{1,2})?`;
const DATE = String.raw`\d{1,2}\/\d{1,2}(?:\/(?:\d{4}|\d{2}))?`;
const TIME = String.raw`\d{1,2}:\d{2}(?::\d{2})?(?:\s?[AaPp][Mm])?`;

// "[12/11/2025, 19:32:10] Nome: texto" | "[19:32, 12/11/2025] Nome: texto" | "12/11/2025 19:32 - Nome: texto"
const PREFIXES = [
  new RegExp(String.raw`^\[(?<date>${DATE}),?\s+${TIME}\]\s*(?<rest>.*)$`),
  new RegExp(String.raw`^\[${TIME},\s*(?<date>${DATE})\]\s*(?<rest>.*)$`),
  new RegExp(String.raw`^(?<date>${DATE}),?\s+${TIME}\s+-\s+(?<rest>.*)$`),
];
const SENDER = /^([^:]{1,60}):\s?(.*)$/;
const NOISE = /^<.*>$|m[ií]dia oculta|mensagem (foi )?apagada|imagem ocultada|^https?:\/\//i;

const MONTHS = ["janeiro", "fevereiro", "março", "abril", "maio", "junho", "julho", "agosto", "setembro", "outubro", "novembro", "dezembro"];
const WEEKDAY = /\b(segunda|ter[çc]a|quarta|quinta|sexta|s[áa]bado|domingo|seg|ter|qua|qui|sex|s[áa]b|dom)(-feira)?\b\.?/gi;
const SESSION_TITLE = /^(treino|ficha)\b|^[a-f]$/i;
const GROUP_TITLE = /^(dia d[eo]|push|pull|legs?|upper|lower|superior(es)?|inferior(es)?|peito|costas|pernas?|ombros?|b[íi]ceps|tr[íi]ceps|bra[çc]os?|gl[úu]teos?|full ?body|cardio)\b/i;

// "Supino reto: 3/8" é 3 séries de 8, não 3 de agosto.
const SLASH_SCHEME = /^(.*\p{L}.*?)\s*:\s*(10|[1-9])\s?\/\s?(\d{1,3})\s*[*_~]*$/u;
const NOT_EXERCISE = /^(treino|ficha|dia|data|segunda|ter[çc]a|quarta|quinta|sexta|s[áa]bado|domingo)(?!\p{L})/iu;
// "Quarta:", "Segunda: Peito", "Sábado (foi o de sexta):"
const WEEKDAY_HEADING = /^(segunda|ter[çc]a|quarta|quinta|sexta|s[áa]bado|domingo)(?:-feira)?(?!\p{L})\s*(?:\([^)]*\))?\s*(?::\s*(.*))?$/iu;
const WEEKDAY_ORDER = ["do", "se", "te", "qu", "qi", "sx", "sa"];
const weekdayNumber = (name: string) => {
  const key = name.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase();
  return WEEKDAY_ORDER.indexOf(key === "quinta" ? "qi" : key === "sexta" ? "sx" : key.slice(0, 2));
};

const num = (value: string) => Number(value.replace(",", "."));
const tidy = (value: string) =>
  value.replace(/[*_~]/g, "").replace(/\s+/g, " ").replace(/^[\s\-–—•:.,;|/=()>✅]+|[\s\-–—•:,;|/=(>]+$/g, "").trim();

function toIso(day: number, month: number, year: number | null, reference: string): string | null {
  const build = (y: number) => {
    const date = new Date(Date.UTC(y, month - 1, day));
    return date.getUTCMonth() === month - 1 && date.getUTCDate() === day ? date.toISOString().slice(0, 10) : null;
  };
  if (year !== null) return build(year < 100 ? 2000 + year : year);
  const refYear = Number(reference.slice(0, 4));
  // Sem ano: a data mais recente que não passa da referência (cobre a virada do ano e 29/02).
  for (let y = refYear; y > refYear - 5; y -= 1) {
    const iso = build(y);
    if (iso && iso <= reference) return iso;
  }
  return null;
}

function dateFromParts(raw: string, reference: string): string | null {
  const [day, month, year] = raw.split(/[/.-]/).map(Number);
  return toIso(day, month, year ?? null, reference);
}

type Measures = { name: string; note: string | null; sets: ParsedSet[]; rpeOnly: number[] | null; hasLoad: boolean; hasReps: boolean; warnings: string[] };

function readMeasures(line: string): Measures | null {
  const warnings: string[] = [];
  let rpes: number[] = [];
  const loads: number[] = [];
  const blocks: { count: number; reps: number[] }[] = [];
  let found = false;
  const take = (text: string, re: RegExp, fn: (...groups: string[]) => void) =>
    text.replace(re, (_match, ...args) => {
      found = true;
      fn(...(args as string[]));
      return "\u0001";
    });

  let text = line.replace(/×/g, "x");
  text = take(text, /(?:\b(?:pse|rpe)(?![a-z])\s*(?:de\s+)?[:=-]?\s*|@\s*)(\d{1,2}(?:[.,]\d)?(?:(?:\/|\s?-\s?)\d{1,2}(?:[.,]\d)?)*)/gi, (raw) => {
    const values = raw.includes("/") ? raw.split("/").map(num) : [Math.max(...raw.split("-").map(num))];
    if (raw.includes("-")) warnings.push(`PSE ${raw}: usado o maior valor.`);
    rpes = values.map((value) => {
      const rounded = Math.round(value);
      if (rounded !== value) warnings.push(`PSE ${String(value).replace(".", ",")} arredondado para ${rounded}.`);
      return rounded;
    });
  });

  const toKg = (raw: string, unit = "kg") =>
    raw.split("/").map((value) => (/^l/i.test(unit) ? Math.round(num(value) * 45.3592) / 100 : num(value)));
  const UNIT = String.raw`(kgs?|quilos?|lbs?|libras?)\b`;
  // 40kg x 10
  text = take(text, new RegExp(String.raw`(${NUM})\s*${UNIT}\s*x\s*(\d{1,3})(?!\s*(?:x|kg))`, "gi"), (load, unit, reps) => {
    loads.push(...toKg(load, unit));
    blocks.push({ count: 1, reps: [Number(reps)] });
  });
  // 3x10x40kg | 3x10 | 3x12/10/8 | 3x8-12
  text = take(text, /\b(\d{1,2})\s*x\s*(\d{1,3}(?:\/\d{1,3})*)(?:\s?(?:-|a)\s?(\d{1,3}))?(?:\s*x\s*(\d{1,4}(?:[.,]\d{1,2})?)\s*(?:kgs?\b)?)?(?!\s*(?:kg|lb)|[\d,.]*\d)/gi, (count, reps, max, load) => {
    if (max) warnings.push(`Faixa de repetições ${reps}-${max}: usado o menor valor.`);
    blocks.push({ count: Number(count), reps: reps.split("/").map(Number) });
    if (load) loads.push(num(load));
  });
  // 3x40kg: séries sem repetições
  text = take(text, new RegExp(String.raw`\b(\d{1,2})\s*x\s*(${NUM})\s*${UNIT}`, "gi"), (count, load, unit) => {
    blocks.push({ count: Number(count), reps: [0] });
    loads.push(...toKg(load, unit));
  });
  text = take(text, new RegExp(String.raw`(?:\b(?:carga|peso)\s*[:=]?\s*)?(${NUM}(?:\/${NUM})*)\s*${UNIT}`, "gi"), (load, unit) => {
    loads.push(...toKg(load, unit));
  });
  text = take(text, new RegExp(String.raw`\b(?:carga|peso)\s*[:=]?\s*(${NUM})`, "gi"), (load) => { loads.push(num(load)); });
  text = take(text, /\b(?:peso (?:do )?corpo(?:ral)?|sem (?:peso|carga))\b/gi, () => { loads.push(0); });
  text = take(text, /\b(\d{1,2})\s*s[ée]ries?\b(?:\s*(?:de|com)?\s*(\d{1,3})(?:\s*rep(?:s|eti[çc][õo]es)?\b)?)?/gi, (count, reps) => {
    blocks.push({ count: Number(count), reps: [Number(reps ?? 0)] });
  });
  text = take(text, /\b(\d{1,3}(?:\/\d{1,3})*)\s*(?:reps?|repeti[çc][õo]es)\b/gi, (reps) => {
    const list = reps.split("/").map(Number);
    if (blocks.length === 1 && blocks[0].reps[0] === 0) blocks[0].reps = list;
    else blocks.push({ count: list.length, reps: list });
  });

  if (!found) return null;

  const parts = text.split("\u0001");
  let name = tidy(parts[0]);
  // "Supino 40 pse 8": número solto no fim do nome é a carga ("45" costuma ser o ângulo do aparelho).
  const trailing = loads.length === 0 ? name.match(new RegExp(String.raw`^(.*\D)\s(${NUM})$`)) : null;
  if (trailing && !(trailing[2] === "45" && /leg|inclinado/i.test(trailing[1]))) {
    name = tidy(trailing[1]);
    loads.push(num(trailing[2]));
    warnings.push(`"${trailing[2]}" foi lido como carga em kg.`);
  }
  if (/\d/.test(parts.slice(1).join(" "))) warnings.push("Há um número nesta linha que não foi usado: confira.");
  let note: string | null = tidy(parts.slice(1).join(" ").replace(/\s[-–|,;/x]\s/g, " ")) || null;
  if (!/\p{L}{2}/u.test(name)) {
    name = note && /\p{L}{3}/u.test(note) && parts[0].trim() === "" && loads.length > 0 && /^\d/.test(line.trim()) ? note : "";
    if (name) note = null;
  }
  if (note && !/\p{L}/u.test(note)) note = null;
  if (note && !note.includes("(")) note = note.replace(/\)/g, "").trim();

  if (loads.length === 0 && blocks.length === 0) {
    return { name, note, sets: [], rpeOnly: rpes, hasLoad: false, hasReps: false, warnings };
  }

  // Uma carga por bloco ("1x12 40kg, 1x10 45kg") ou uma por série ("3x10 40/45/50kg").
  const perBlock = blocks.length > 1 && loads.length === blocks.length;
  const reps: number[] = [];
  const setLoads: number[] = [];
  blocks.forEach((block, index) => {
    for (let i = 0; i < Math.max(block.count, block.reps.length); i += 1) {
      reps.push(block.reps[Math.min(i, block.reps.length - 1)]);
      if (perBlock) setLoads.push(loads[index]);
    }
  });
  const total = Math.max(reps.length, perBlock ? 0 : loads.length, blocks.length === 0 ? rpes.length : 0, 1);
  const at = (list: number[], index: number) => list[Math.min(index, list.length - 1)];
  if (!perBlock && loads.length > 1 && reps.length > 1 && loads.length !== reps.length) {
    warnings.push("Quantidade de cargas diferente da de séries: a última foi repetida.");
  }
  const sets = Array.from({ length: total }, (_unused, index): ParsedSet => ({
    load_kg: loads.length === 0 ? 0 : perBlock ? setLoads[index] : at(loads, index),
    reps: reps.length === 0 ? 0 : at(reps, index),
    rpe: rpes.length === 0 ? null : at(rpes, index),
    notes: index === 0 ? note : null,
  }));
  return { name, note, sets, rpeOnly: null, hasLoad: loads.length > 0, hasReps: blocks.length > 0, warnings };
}

export function parseWorkoutText(input: string, today: string): ParseResult {
  const issues: ParseIssue[] = [];
  const sessions: ParsedSession[] = [];
  let session: ParsedSession | null = null;
  let date: string | null = null;
  let postedDate: string | null = null;
  let sender: string | null = null;
  let current: ParsedExercise | null = null;
  const withoutLoad = new Set<ParsedExercise>();
  // Linhas de carga/PSE que vêm depois de um "3x8" sem carga: uma por série.
  const perSet = new Map<ParsedExercise, { loads: number[]; rpes: number[] }>();
  let dateFromBody = false;

  const lines = input.replace(/[\u200e\u200f\u202a-\u202e\ufeff]/g, "").replace(/[\u00a0\u202f]/g, " ").split(/\r?\n/);
  const content: { line: number; text: string; posted: string | null; sender: string | null }[] = [];

  lines.forEach((original, index) => {
    let text = original.trim().slice(0, 300);
    const prefix = PREFIXES.map((re) => text.match(re)).find(Boolean);
    if (prefix?.groups) {
      const withSender = prefix.groups.rest.match(SENDER);
      postedDate = dateFromParts(prefix.groups.date, today);
      sender = withSender?.[1].trim() ?? null;
      text = withSender?.[2].trim() ?? ""; // sem remetente = aviso do sistema
    }
    if (/[\p{L}\p{N}]/u.test(text) && !NOISE.test(text)) content.push({ line: index + 1, text, posted: postedDate, sender });
  });

  const open = (title: string | null, from: string | null) => {
    if (!date) return null;
    session = { date, title: title?.slice(0, 120) || DEFAULT_TITLE, sender: from, exercises: [] };
    sessions.push(session);
    current = null;
    return session;
  };

  let lastPosted: string | null = null;
  let lastSender: string | null = null;
  content.forEach((entry, position) => {
    if (entry.posted !== lastPosted || entry.sender !== lastSender) {
      lastPosted = entry.posted;
      lastSender = entry.sender;
      date = entry.posted;
      dateFromBody = false;
      session = null;
      current = null;
    }
    const issue = (reason: string) => issues.push({ line: entry.line, text: entry.text, reason });
    const reference = entry.posted ?? today;
    let text = entry.text;
    const scheme = text.match(SLASH_SCHEME);
    if (scheme && !NOT_EXERCISE.test(tidy(scheme[1]))) text = `${scheme[1]} ${scheme[2]}x${scheme[3]}`;

    // Data escrita no corpo: no começo da linha, ou em linha que só tem título + data.
    const long = text.match(/\b(\d{1,2})\s+de\s+(\p{L}+)(?:\s+de\s+(\d{4}))?/iu);
    const monthIndex = long ? MONTHS.indexOf(long[2].toLowerCase()) : -1;
    const short = text.match(/(?<![\d/.,])(\d{1,2}\/\d{1,2}(?:\/(?:\d{4}|\d{2}))?|\d{1,2}[.-]\d{1,2}[.-](?:\d{4}|\d{2}))(?![\d/]|\s*(?:kg|lb|reps?))/i);
    const raw = monthIndex >= 0 ? long![0] : short?.[0];
    if (raw) {
      const at = text.indexOf(raw);
      const before = tidy(text.slice(0, at).replace(WEEKDAY, "").replace(/^(dia|data)\b/i, ""));
      const after = tidy(text.slice(at + raw.length).replace(WEEKDAY, ""));
      const isHeader = before === "" ? after === "" || /^\p{L}/u.test(after) : !/\d/.test(before + after) && !readMeasures(text);
      if (isHeader && !(before === "" && /^(pse|rpe|reps?|kg)\b/i.test(after))) {
        const parsed = monthIndex >= 0
          ? toIso(Number(long![1]), monthIndex + 1, long![3] ? Number(long![3]) : null, reference)
          : dateFromParts(raw, reference);
        if (!parsed || parsed > today) {
          issue("Data inválida ou no futuro.");
          date = null;
          session = null;
          current = null;
          return;
        }
        date = parsed;
        dateFromBody = true;
        const rest = [before, after].filter(Boolean).join(" ");
        if (rest === "" || !readMeasures(rest)) {
          open(rest || null, entry.sender);
          return;
        }
        open(null, entry.sender);
        text = rest;
      }
    }

    if (!date) {
      issue("Sem data: escreva a data (ex.: 12/11) antes deste treino.");
      return;
    }

    const heading = tidy(text).match(WEEKDAY_HEADING);
    const headingTitle = heading?.[2]?.trim() ?? "";
    if (heading && !readMeasures(headingTitle)) {
      const used = session !== null && (session as ParsedSession).exercises.length > 0;
      if (used && dateFromBody) {
        // Outro treino no mesmo texto, só com o dia da semana: avança até esse dia.
        const day = new Date(`${date}T00:00:00Z`);
        const diff = (weekdayNumber(heading[1]) - day.getUTCDay() + 7) % 7;
        day.setUTCDate(day.getUTCDate() + diff);
        const next = day.toISOString().slice(0, 10);
        if (diff > 0 && next <= today) {
          date = next;
          issue("Data deduzida pelo dia da semana: confira.");
        } else if (diff > 0) {
          issue("Dia da semana no futuro: mantida a data anterior. Confira.");
        }
        open(headingTitle || null, entry.sender);
      } else if (used) {
        if (headingTitle) open(headingTitle, entry.sender);
      } else if (headingTitle) {
        if (!session) open(headingTitle, entry.sender);
        else if ((session as ParsedSession).title === DEFAULT_TITLE) (session as ParsedSession).title = headingTitle.slice(0, 120);
      }
      current = null;
      return;
    }

    const measures = readMeasures(text);
    if (!measures) {
      const name = tidy(text.replace(/^\s*\d{1,2}\s*[).ºª-]\s*/, ""));
      const next = content[position + 1];
      const nextMeasures = next && next.posted === entry.posted && next.sender === entry.sender ? readMeasures(next.text) : null;
      if (SESSION_TITLE.test(name)) {
        if (session && session.exercises.length === 0 && session.title === DEFAULT_TITLE) session.title = name.slice(0, 120);
        else open(name, entry.sender);
      } else if (/\p{L}{2}/u.test(name) && nextMeasures && nextMeasures.name === "") {
        const target = session ?? open(null, entry.sender)!;
        current = { raw_name: name.slice(0, 120), line: entry.line, sets: [] };
        target.exercises.push(current);
      } else if (GROUP_TITLE.test(name) && (!session || (session.exercises.length === 0 && session.title === DEFAULT_TITLE))) {
        if (session) session.title = name.slice(0, 120);
        else open(name, entry.sender);
      } else {
        issue("Linha não reconhecida: não será importada.");
      }
      return;
    }

    measures.warnings.forEach((warning) => issue(warning));
    const bad = measures.sets.some((set) => set.load_kg > 1000 || set.reps > 200) ||
      [...measures.sets.map((set) => set.rpe), ...(measures.rpeOnly ?? [])].some((rpe) => rpe !== null && (rpe < 1 || rpe > 10));
    if (bad) {
      issue("Valor fora do limite (PSE 1–10, até 1000 kg e 200 repetições): linha não importada.");
      return;
    }

    const name = tidy(measures.name.replace(/^\s*\d{1,2}\s*[).ºª-]\s*/, ""));
    if (name) {
      const target = session ?? open(null, entry.sender)!;
      current = { raw_name: name.slice(0, 120), line: entry.line, sets: [] };
      target.exercises.push(current);
    }
    if (!current) {
      issue("Carga sem exercício: escreva o nome na mesma linha ou na linha de cima.");
      return;
    }
    const fresh = measures.sets;
    if (!name && withoutLoad.has(current) && (measures.rpeOnly || (measures.hasLoad && !measures.hasReps))) {
      // shortcut: a ordem das linhas define a série; um PSE faltando no meio desloca os seguintes.
      const values = perSet.get(current) ?? { loads: [], rpes: [] };
      perSet.set(current, values);
      if (measures.rpeOnly) values.rpes.push(...measures.rpeOnly);
      else {
        values.loads.push(...fresh.map((set) => set.load_kg));
        values.rpes.push(...fresh.flatMap((set) => (set.rpe === null ? [] : [set.rpe])));
        if (fresh[0]?.notes) current.sets[0].notes ??= fresh[0].notes;
      }
      return;
    }
    if (measures.rpeOnly) {
      const list = measures.rpeOnly;
      if (current.sets.length === 0) issue("PSE sem carga: informe a carga do exercício.");
      current.sets.forEach((set, index) => { set.rpe ??= list[Math.min(index, list.length - 1)]; });
      return;
    }
    if (!measures.hasLoad) {
      const only = current.sets.length === 1 && current.sets[0].reps === 0 ? current.sets[0] : null;
      if (only && !withoutLoad.has(current)) {
        // "40kg" em uma linha e "3x10" na seguinte.
        current.sets = fresh.map((set) => ({ ...set, load_kg: only.load_kg, rpe: set.rpe ?? only.rpe }));
        return;
      }
      withoutLoad.add(current);
    }
    current.sets.push(...fresh);
    if (current.sets.length > 50) {
      current.sets.length = 50;
      issue("Mais de 50 séries no exercício: o excedente foi ignorado.");
    }
  });

  for (const [exercise, { loads, rpes }] of perSet) {
    const declared = exercise.sets.length;
    if (loads.length > 1 && loads.length !== declared) {
      issues.push({ line: exercise.line, text: exercise.raw_name, reason: "Quantidade de cargas diferente da de séries: confira." });
    }
    const total = Math.min(50, Math.max(declared, loads.length, rpes.length));
    while (exercise.sets.length < total) exercise.sets.push({ ...exercise.sets[exercise.sets.length - 1], notes: null });
    exercise.sets.forEach((set, index) => {
      if (loads.length) set.load_kg = loads[Math.min(index, loads.length - 1)];
      if (rpes.length) set.rpe = rpes[Math.min(index, rpes.length - 1)];
    });
    if (loads.length) withoutLoad.delete(exercise);
  }

  for (const exercise of withoutLoad) {
    issues.push({ line: exercise.line, text: exercise.raw_name, reason: "Sem carga: será gravado como 0 kg." });
  }
  issues.sort((a, b) => a.line - b.line);

  for (const item of sessions) item.exercises = item.exercises.filter((exercise) => exercise.sets.length > 0);
  return { sessions: sessions.filter((item) => item.exercises.length > 0), issues };
}
