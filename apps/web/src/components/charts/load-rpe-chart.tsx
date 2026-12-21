export type LoadRpePoint = {
  label: string;
  loadKg: number;
  rpe: number;
};

type LoadRpeChartProps = {
  title: string;
  subtitle?: string;
  eyebrow?: string;
  points: LoadRpePoint[];
  unit?: "kg" | "lb";
  footerLabel: string;
  footerValue: string;
  summaryDelta?: string;
  comparison?: string;
};

function formatNumber(value: number): string {
  return value.toFixed(1).replace(".", ",");
}

export function LoadRpeChart({
  title,
  subtitle,
  eyebrow = "Carga × PSE médio",
  points,
  unit = "kg",
  footerLabel,
  footerValue,
  summaryDelta,
  comparison,
}: LoadRpeChartProps) {
  const loads = points.map((p) => p.loadKg);
  const minLoad = Math.min(...loads);
  const maxLoad = Math.max(...loads);
  const span = Math.max(maxLoad - minLoad, 1);

  return (
    <div className="flex flex-col justify-between gap-6 rounded-2xl bg-vitta-ink p-6 text-vitta-paper">
      <div className="space-y-2">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <p className="font-mono text-xs font-medium text-vitta-volt">{eyebrow}</p>
          {summaryDelta ? (
            <span className="font-mono text-xs font-medium text-vitta-volt tabular-nums">
              {summaryDelta}
            </span>
          ) : null}
        </div>
        <h2 className="text-balance text-xl font-semibold leading-[1.2] tracking-[-0.015em]">
          {title}
        </h2>
        {subtitle ? (
          <p className="max-w-[52ch] text-pretty text-sm leading-[1.5] text-vitta-mono">
            {subtitle}
          </p>
        ) : null}
        {comparison ? (
          <p className="font-mono text-xs text-vitta-mono tabular-nums">{comparison}</p>
        ) : null}
      </div>

      <div
        className="grid items-end gap-2.5 pt-2"
        style={{ gridTemplateColumns: `repeat(${points.length}, minmax(0, 1fr))` }}
      >
        {points.map((point, index) => {
          const isLast = index === points.length - 1;
          const heightPct = Math.round(28 + ((point.loadKg - minLoad) / span) * 68);
          const displayLoad =
            unit === "lb" ? Math.round(point.loadKg * 2.20462) : point.loadKg;

          return (
            <div key={point.label} className="flex flex-col items-center gap-2">
              <div className="flex h-6 w-6 items-center justify-center rounded-full bg-vitta-orange font-mono text-[11px] font-semibold text-vitta-ink tabular-nums">
                {formatNumber(point.rpe)}
              </div>

              <div className="flex h-36 w-full flex-col justify-end rounded-lg bg-white/10 p-1">
                <div
                  className={`w-full rounded ${
                    isLast ? "bg-vitta-volt" : "bg-vitta-paper"
                  }`}
                  style={{ height: `${heightPct}%` }}
                  title={`${point.label}: ${formatNumber(displayLoad)} ${unit}, PSE ${formatNumber(point.rpe)}`}
                />
              </div>

              <div className="text-center font-mono tabular-nums">
                <p
                  className={`text-xs font-medium ${
                    isLast ? "text-vitta-volt" : "text-vitta-paper"
                  }`}
                >
                  {unit === "lb" ? displayLoad : formatNumber(displayLoad)}
                </p>
                <p className="text-[11px] text-vitta-mono/80">{point.label}</p>
              </div>
            </div>
          );
        })}
      </div>

      <div className="flex flex-wrap items-center justify-between gap-2 border-t border-white/15 pt-4 text-sm">
        <span className="text-vitta-mono">{footerLabel}</span>
        <span className="font-mono font-semibold text-vitta-volt tabular-nums">
          {footerValue}
        </span>
      </div>
    </div>
  );
}
