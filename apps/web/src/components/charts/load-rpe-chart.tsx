"use client";

import { useEffect, useState } from "react";
import { Activity, TrendingUp } from "lucide-react";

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

const SVG_WIDTH = 640;
const SVG_HEIGHT = 248;
const PAD_LEFT = 54;
const PAD_RIGHT = 44;
const PAD_TOP = 24;
const PAD_BOTTOM = 38;
const PLOT_WIDTH = SVG_WIDTH - PAD_LEFT - PAD_RIGHT;
const PLOT_HEIGHT = SVG_HEIGHT - PAD_TOP - PAD_BOTTOM;

function toUnit(kg: number, unit: "kg" | "lb"): number {
  return unit === "lb" ? Math.round(kg * 2.20462) : kg;
}

function formatWeight(value: number, unit: "kg" | "lb"): string {
  if (unit === "lb") return `${Math.round(value)} lb`;
  return `${value.toFixed(1).replace(".", ",")} kg`;
}

function formatRpe(value: number): string {
  return value.toFixed(1).replace(".", ",");
}

function buildPolyline(coords: Array<{ x: number; y: number }>): string {
  return coords.map((pt) => `${pt.x.toFixed(1)},${pt.y.toFixed(1)}`).join(" ");
}

function buildAreaPath(coords: Array<{ x: number; y: number }>): string {
  if (coords.length === 0) return "";
  const bottomY = PAD_TOP + PLOT_HEIGHT;
  const line = coords
    .map((pt, index) => `${index === 0 ? "M" : "L"}${pt.x.toFixed(1)},${pt.y.toFixed(1)}`)
    .join(" ");
  const last = coords[coords.length - 1];
  const first = coords[0];
  return `${line} L${last.x.toFixed(1)},${bottomY.toFixed(1)} L${first.x.toFixed(1)},${bottomY.toFixed(1)} Z`;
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
  const [selectedIndex, setSelectedIndex] = useState(Math.max(points.length - 1, 0));
  const [showRpe, setShowRpe] = useState(true);

  useEffect(() => {
    setSelectedIndex(Math.max(points.length - 1, 0));
  }, [title, points.length]);

  const safeIndex = Math.min(Math.max(selectedIndex, 0), Math.max(points.length - 1, 0));
  const activePoint = points[safeIndex];
  const prevPoint = safeIndex > 0 ? points[safeIndex - 1] : null;

  if (points.length === 0) {
    return null;
  }

  const displayLoads = points.map((p) => toUnit(p.loadKg, unit));
  const minLoadRaw = Math.min(...displayLoads);
  const maxLoadRaw = Math.max(...displayLoads);
  const loadPadding = Math.max((maxLoadRaw - minLoadRaw) * 0.25, unit === "lb" ? 5 : 2.5);
  const loadMin = Math.max(0, minLoadRaw - loadPadding);
  const loadMax = maxLoadRaw + loadPadding;
  const loadSpan = Math.max(loadMax - loadMin, 1);

  const rpeMin = 6;
  const rpeMax = 10;
  const rpeSpan = rpeMax - rpeMin;

  const stepX = points.length > 1 ? PLOT_WIDTH / (points.length - 1) : 0;

  const loadCoords = points.map((pt, index) => {
    const value = toUnit(pt.loadKg, unit);
    const x = PAD_LEFT + (points.length > 1 ? index * stepX : PLOT_WIDTH / 2);
    const y = PAD_TOP + PLOT_HEIGHT - ((value - loadMin) / loadSpan) * PLOT_HEIGHT;
    return { x, y, value };
  });

  const rpeCoords = points.map((pt, index) => {
    const clampedRpe = Math.min(Math.max(pt.rpe, rpeMin), rpeMax);
    const x = PAD_LEFT + (points.length > 1 ? index * stepX : PLOT_WIDTH / 2);
    const y = PAD_TOP + PLOT_HEIGHT - ((clampedRpe - rpeMin) / rpeSpan) * PLOT_HEIGHT;
    return { x, y, value: pt.rpe };
  });

  const gridTicks = [0, 0.33, 0.66, 1];
  const activeLoadCoord = loadCoords[safeIndex];

  const deltaFromPrev =
    activePoint && prevPoint
      ? toUnit(activePoint.loadKg, unit) - toUnit(prevPoint.loadKg, unit)
      : null;

  const formattedDelta =
    deltaFromPrev === null
      ? "Início do período"
      : deltaFromPrev === 0
        ? "0,0 vs anterior"
        : `${deltaFromPrev > 0 ? "+" : ""}${
            unit === "lb"
              ? `${Math.round(deltaFromPrev)} lb`
              : `${deltaFromPrev.toFixed(1).replace(".", ",")} kg`
          } vs anterior`;

  return (
    <div className="flex flex-col gap-5 rounded-2xl bg-vitta-ink p-6 text-vitta-paper">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-start">
        <div className="space-y-1.5">
          <p className="font-mono text-xs font-medium text-vitta-volt">{eyebrow}</p>
          <h2 className="text-balance text-xl font-semibold leading-[1.2] tracking-[-0.015em]">
            {title}
          </h2>
          {subtitle ? (
            <p className="max-w-[54ch] text-pretty text-sm leading-[1.5] text-vitta-mono">
              {subtitle}
            </p>
          ) : null}
          {comparison ? (
            <p className="font-mono text-xs text-vitta-mono tabular-nums">{comparison}</p>
          ) : null}
        </div>

        <div className="flex flex-wrap items-center gap-2 sm:justify-end">
          {summaryDelta ? (
            <span className="inline-flex items-center gap-1.5 whitespace-nowrap rounded-lg bg-white/10 px-3 py-1.5 font-mono text-xs font-medium text-vitta-volt tabular-nums">
              <TrendingUp size={14} strokeWidth={1.75} />
              {summaryDelta}
            </span>
          ) : null}

          <button
            type="button"
            onClick={() => setShowRpe((prev) => !prev)}
            aria-pressed={showRpe}
            className={`inline-flex min-h-[36px] items-center gap-2 whitespace-nowrap rounded-lg border px-3 py-1.5 font-mono text-xs font-medium transition-colors focus:outline-none focus-visible:ring-2 focus-visible:ring-vitta-volt/50 ${
              showRpe
                ? "border-vitta-orange/60 bg-vitta-orange/15 text-vitta-paper"
                : "border-white/20 bg-transparent text-vitta-mono hover:text-vitta-paper"
            }`}
          >
            <Activity size={14} strokeWidth={1.75} className="text-vitta-orange" />
            {showRpe ? "Ocultar PSE" : "Mostrar PSE"}
          </button>
        </div>
      </div>

      {/* Legenda explícita com distinção de forma/traço (não depende apenas de cor) */}
      <div className="flex flex-wrap items-center justify-between gap-3 border-y border-white/10 py-3">
        <div className="flex flex-wrap items-center gap-5 font-mono text-xs text-vitta-mono">
          <span className="inline-flex items-center gap-2 whitespace-nowrap">
            <svg width="24" height="10" aria-hidden="true">
              <line x1="0" y1="5" x2="24" y2="5" stroke="#D7FF3E" strokeWidth="2.5" />
              <circle cx="12" cy="5" r="3" fill="#D7FF3E" />
            </svg>
            Carga ({unit}) — linha contínua
          </span>

          {showRpe ? (
            <span className="inline-flex items-center gap-2 whitespace-nowrap">
              <svg width="24" height="10" aria-hidden="true">
                <line
                  x1="0"
                  y1="5"
                  x2="24"
                  y2="5"
                  stroke="#FF4D1F"
                  strokeWidth="2"
                  strokeDasharray="5 4"
                />
                <rect x="9" y="2" width="6" height="6" rx="1" fill="#FF4D1F" />
              </svg>
              PSE médio (1–10) — tracejada
            </span>
          ) : null}
        </div>

        {/* Leitura rápida do ponto ativo (atualiza por mouse ou teclado) */}
        {activePoint ? (
          <div className="flex flex-wrap items-center gap-x-4 gap-y-1 font-mono text-xs tabular-nums">
            <span className="text-vitta-mono">{activePoint.label}</span>
            <span className="font-semibold text-vitta-volt">
              {formatWeight(toUnit(activePoint.loadKg, unit), unit)}
            </span>
            <span className="text-vitta-paper/80">{formattedDelta}</span>
            {showRpe ? (
              <span className="font-semibold text-vitta-orange">
                PSE {formatRpe(activePoint.rpe)}
              </span>
            ) : null}
          </div>
        ) : null}
      </div>

      {/* Gráfico SVG responsivo */}
      <div className="relative w-full">
        <svg
          viewBox={`0 0 ${SVG_WIDTH} ${SVG_HEIGHT}`}
          className="h-auto w-full overflow-visible"
          role="img"
          aria-label={`Gráfico de linha de ${title} mostrando evolução de carga${showRpe ? " e PSE médio" : ""}`}
        >
          {/* Grid horizontal e eixos Y */}
          {gridTicks.map((ratio) => {
            const y = PAD_TOP + PLOT_HEIGHT - ratio * PLOT_HEIGHT;
            const loadTick = loadMin + ratio * loadSpan;
            const rpeTick = rpeMin + ratio * rpeSpan;
            return (
              <g key={ratio}>
                <line
                  x1={PAD_LEFT}
                  y1={y}
                  x2={SVG_WIDTH - PAD_RIGHT}
                  y2={y}
                  stroke="#F4EFE6"
                  strokeOpacity={ratio === 0 ? 0.22 : 0.1}
                  strokeWidth="1"
                />
                <text
                  x={PAD_LEFT - 10}
                  y={y + 4}
                  textAnchor="end"
                  className="fill-vitta-mono font-mono text-[11px] tabular-nums"
                >
                  {unit === "lb" ? Math.round(loadTick) : loadTick.toFixed(0)}
                </text>
                {showRpe ? (
                  <text
                    x={SVG_WIDTH - PAD_RIGHT + 10}
                    y={y + 4}
                    textAnchor="start"
                    className="fill-vitta-orange font-mono text-[11px] tabular-nums"
                  >
                    {rpeTick.toFixed(1).replace(".", ",")}
                  </text>
                ) : null}
              </g>
            );
          })}

          {/* Linha guia vertical no ponto selecionado */}
          {activeLoadCoord ? (
            <line
              x1={activeLoadCoord.x}
              y1={PAD_TOP}
              x2={activeLoadCoord.x}
              y2={PAD_TOP + PLOT_HEIGHT}
              stroke="#F4EFE6"
              strokeOpacity="0.28"
              strokeDasharray="3 3"
              strokeWidth="1"
            />
          ) : null}

          {/* Área sutil sob a curva de carga */}
          <path d={buildAreaPath(loadCoords)} fill="#D7FF3E" fillOpacity="0.09" />

          {/* Linha de Carga (contínua) */}
          <polyline
            fill="none"
            stroke="#D7FF3E"
            strokeWidth="2.5"
            strokeLinejoin="round"
            strokeLinecap="round"
            points={buildPolyline(loadCoords)}
          />

          {/* Linha de PSE médio (tracejada) */}
          {showRpe ? (
            <polyline
              fill="none"
              stroke="#FF4D1F"
              strokeWidth="2"
              strokeDasharray="5 5"
              strokeLinejoin="round"
              strokeLinecap="round"
              points={buildPolyline(rpeCoords)}
            />
          ) : null}

          {/* Marcadores de PSE (quadrado arredondado para distinção visual) */}
          {showRpe
            ? rpeCoords.map((pt, index) => {
                const isSelected = index === safeIndex;
                return (
                  <rect
                    key={`rpe-${points[index].label}`}
                    x={pt.x - (isSelected ? 4.5 : 3.5)}
                    y={pt.y - (isSelected ? 4.5 : 3.5)}
                    width={isSelected ? 9 : 7}
                    height={isSelected ? 9 : 7}
                    rx="1.5"
                    fill="#FF4D1F"
                    stroke="#14110F"
                    strokeWidth="1.5"
                  />
                );
              })
            : null}

          {/* Pontos de Carga (círculo, último/ativo destacado) */}
          {loadCoords.map((pt, index) => {
            const isSelected = index === safeIndex;
            const isLast = index === points.length - 1;
            return (
              <g key={`load-${points[index].label}`}>
                {isSelected ? (
                  <circle
                    cx={pt.x}
                    cy={pt.y}
                    r="10"
                    fill="#D7FF3E"
                    fillOpacity="0.18"
                  />
                ) : null}
                <circle
                  cx={pt.x}
                  cy={pt.y}
                  r={isSelected ? 5.5 : isLast ? 4.5 : 3.5}
                  fill={isSelected || isLast ? "#D7FF3E" : "#F4EFE6"}
                  stroke="#14110F"
                  strokeWidth="2"
                />
              </g>
            );
          })}

          {/* Rótulos do eixo X */}
          {loadCoords.map((pt, index) => {
            const isSelected = index === safeIndex;
            return (
              <text
                key={`x-${points[index].label}`}
                x={pt.x}
                y={SVG_HEIGHT - 12}
                textAnchor="middle"
                className={`font-mono text-[11px] tabular-nums ${
                  isSelected ? "fill-vitta-volt font-semibold" : "fill-vitta-mono"
                }`}
              >
                {points[index].label}
              </text>
            );
          })}

          {/* Áreas interativas focáveis (teclado + mouse) cobrindo cada coluna */}
          {loadCoords.map((pt, index) => {
            const hitWidth = Math.max(stepX, 44);
            const item = points[index];
            return (
              <g
                key={`hit-${item.label}`}
                role="button"
                tabIndex={0}
                aria-label={`${item.label}: ${formatWeight(toUnit(item.loadKg, unit), unit)}, PSE ${formatRpe(item.rpe)}`}
                onMouseEnter={() => setSelectedIndex(index)}
                onFocus={() => setSelectedIndex(index)}
                onClick={() => setSelectedIndex(index)}
                onKeyDown={(event) => {
                  if (event.key === "Enter" || event.key === " ") {
                    event.preventDefault();
                    setSelectedIndex(index);
                  }
                }}
                className="cursor-pointer outline-none"
              >
                <rect
                  x={pt.x - hitWidth / 2}
                  y={PAD_TOP}
                  width={hitWidth}
                  height={PLOT_HEIGHT + 24}
                  fill="transparent"
                />
              </g>
            );
          })}
        </svg>
      </div>

      {/* Controles de sessão acessíveis (alvos ≥ 40–44px no touch) */}
      <div className="flex flex-wrap items-center justify-between gap-3 border-t border-white/15 pt-4">
        <div className="flex flex-wrap items-center gap-1.5" role="group" aria-label="Selecionar sessão">
          {points.map((pt, index) => {
            const isSelected = index === safeIndex;
            return (
              <button
                key={pt.label}
                type="button"
                onClick={() => setSelectedIndex(index)}
                aria-pressed={isSelected}
                className={`min-h-[36px] min-w-[40px] rounded-lg px-2.5 font-mono text-xs font-medium tabular-nums transition-colors focus:outline-none focus-visible:ring-2 focus-visible:ring-vitta-volt/50 ${
                  isSelected
                    ? "bg-vitta-volt text-vitta-ink"
                    : "bg-white/5 text-vitta-mono hover:bg-white/10 hover:text-vitta-paper"
                }`}
              >
                {pt.label}
              </button>
            );
          })}
        </div>

        <div className="flex items-center gap-2 text-sm">
          <span className="text-vitta-mono">{footerLabel}</span>
          <span className="font-mono font-semibold text-vitta-volt tabular-nums">
            {footerValue}
          </span>
        </div>
      </div>
    </div>
  );
}
