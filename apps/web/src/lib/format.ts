export function saoPauloDate(date: Date): string {
  return new Intl.DateTimeFormat("en-CA", { timeZone: "America/Sao_Paulo" }).format(date);
}

export function titleKey(title: string): string {
  return title.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().replace(/\s+/g, " ").trim();
}

export function formatKg(value: number): string {
  return `${new Intl.NumberFormat("pt-BR", { maximumFractionDigits: 2 }).format(value)} kg`;
}

// ICU usa "-"; o app mostra o sinal de menos tipográfico.
function formatSigned(value: number, maximumFractionDigits: number): string {
  return new Intl.NumberFormat("pt-BR", { maximumFractionDigits, signDisplay: "exceptZero" })
    .format(value)
    .replace("-", "−");
}

export function formatDeltaKg(value: number): string {
  return `${formatSigned(value, 2)} kg`;
}

export function formatPct(value: number | null): string {
  return value === null ? "—" : `${formatSigned(value, 1)}%`;
}

/** PSE com 1 casa; nulo = "—". */
export function formatRpe(value: number | null): string {
  return value === null ? "—" : value.toFixed(1).replace(".", ",");
}

/** "23.12" no fuso de São Paulo; com o ano ("23.12.25") quando não é o atual. */
export function formatDay(iso: string, now: Date = new Date()): string {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return iso.slice(0, 10);
  const [year, month, day] = saoPauloDate(date).split("-");
  return year === saoPauloDate(now).slice(0, 4) ? `${day}.${month}` : `${day}.${month}.${year.slice(2)}`;
}

/** "qua 23.12", o padrão do app Android. */
export function formatHeaderDate(date: Date): string {
  const weekday = new Intl.DateTimeFormat("pt-BR", { timeZone: "America/Sao_Paulo", weekday: "short" })
    .format(date)
    .replace(".", "")
    .toLowerCase();
  const [, month, day] = saoPauloDate(date).split("-");
  return `${weekday} ${day}.${month}`;
}
