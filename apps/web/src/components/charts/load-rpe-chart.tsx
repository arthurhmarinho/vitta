"use client";

import { useEffect, useState, type ReactNode } from "react";
import { formatDeltaKg, formatKg, formatRpe } from "@/lib/format";

export type LoadRpePoint = {
  label: string;
  loadKg: number;
  rpe: number | null;
};

type LoadRpeChartProps = {
  title: string;
  points: LoadRpePoint[];
  unit?: "kg" | "lb";
  accent?: "orange" | "blue";
  summaryDelta?: string;
  /** Valor de `summaryDelta`: só ganho aparece em verde. */
  summaryDeltaValue?: number;
  comparison?: string;
  headerTabs?: ReactNode;
  footerNote?: string;
};

const SVG_WIDTH = 720;
const SVG_HEIGHT = 200;
const PAD_LEFT = 40;
const PAD_RIGHT = 38;
const PAD_TOP = 16;
const PAD_BOTTOM = 28;
const PLOT_WIDTH = SVG_WIDTH - PAD_LEFT - PAD_RIGHT;
const PLOT_HEIGHT = SVG_HEIGHT - PAD_TOP - PAD_BOTTOM;

function toUnit(kg: number, unit: "kg" | "lb"): number {
  return unit === "lb" ? Math.round(kg * 2.20462) : kg;
}

function formatWeight(value: number, unit: "kg" | "lb"): string {
  if (unit === "lb") return `${Math.round(value)} lb`;
  return formatKg(value);
}

/** Piso do eixo do PSE: 6, ou o par abaixo do menor valor. */
export function rpeFloor(values: Array<number | null>): number {
  const present = values.filter((value): value is number => value !== null);
  return Math.min(6, Math.floor(Math.min(6, ...present) / 2) * 2);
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
  points,
  unit = "kg",
  accent = "orange",
  summaryDelta,
  summaryDeltaValue = 0,
  comparison,
  headerTabs,
  footerNote,
}: LoadRpeChartProps) {
  const [selectedIndex, setSelectedIndex] = useState(Math.max(points.length - 1, 0));
  const [showRpe, setShowRpe] = useState(true);

  useEffect(() => {
    setSelectedIndex(Math.max(points.length - 1, 0));
  }, [title, points.length]);

  if (points.length === 0) {
    return null;
  }

  const safeIndex = Math.min(Math.max(selectedIndex, 0), points.length - 1);
  const activePoint = points[safeIndex];
  const prevPoint = safeIndex > 0 ? points[safeIndex - 1] : null;
  const accentHex = accent === "blue" ? "#2B3BFF" : "#FF4D1F";

  const displayLoads = points.map((p) => toUnit(p.loadKg, unit));
  const minLoadRaw = Math.min(...displayLoads);
  const maxLoadRaw = Math.max(...displayLoads);
  const loadPadding = Math.max((maxLoadRaw - minLoadRaw) * 0.28, unit === "lb" ? 5 : 2.5);
  const loadMin = Math.max(0, minLoadRaw - loadPadding);
  const loadMax = maxLoadRaw + loadPadding;
  const loadSpan = Math.max(loadMax - loadMin, 1);

  const rpeMin = rpeFloor(points.map((p) => p.rpe));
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
    const clampedRpe = Math.min(Math.max(pt.rpe ?? rpeMin, rpeMin), rpeMax);
    const x = PAD_LEFT + (points.length > 1 ? index * stepX : PLOT_WIDTH / 2);
    const y = PAD_TOP + PLOT_HEIGHT - ((clampedRpe - rpeMin) / rpeSpan) * PLOT_HEIGHT;
    return { x, y, value: pt.rpe };
  });
  // Com o histórico importado são muitos pontos: rotula só alguns.
  const labelEvery = Math.ceil(points.length / 12);

  const gridTicks = [0, 0.5, 1];
  const activeLoadCoord = loadCoords[safeIndex];

  const deltaFromPrev =
    activePoint && prevPoint
      ? toUnit(activePoint.loadKg, unit) - toUnit(prevPoint.loadKg, unit)
      : null;

  const formattedDelta =
    deltaFromPrev === null
      ? null
      : unit === "kg"
        ? formatDeltaKg(deltaFromPrev)
        : deltaFromPrev === 0
          ? "0,0"
          : `${deltaFromPrev > 0 ? "+" : ""}${Math.round(deltaFromPrev)} lb`;

  return (
    <div className="rounded-xl border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-baseline gap-2.5">
          <h2 className="text-sm font-semibold text-[var(--app-fg)]">{title}</h2>
          {comparison ? (
            <span className="font-mono text-xs text-[var(--app-fg-muted)] tabular-nums">
              {comparison}
            </span>
          ) : null}
          {summaryDelta ? (
            <span
              className={`rounded-md px-2 py-0.5 font-mono text-xs font-medium tabular-nums ${
                summaryDeltaValue > 0
                  ? "bg-emerald-500/10 text-emerald-700 dark:text-emerald-400"
                  : "bg-[var(--app-surface-muted)] text-[var(--app-fg-muted)]"
              }`}
            >
              {summaryDelta}
            </span>
          ) : null}
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => setShowRpe((prev) => !prev)}
            aria-pressed={showRpe}
            className={`inline-flex h-7 items-center gap-1.5 whitespace-nowrap rounded-md border px-2.5 font-mono text-xs font-medium transition-colors focus:outline-none focus-visible:ring-2 focus-visible:ring-[var(--app-border)] ${
              showRpe
                ? "border-[var(--app-border)] bg-[var(--app-surface-muted)] text-[var(--app-fg)]"
                : "border-[var(--app-border)] bg-transparent text-[var(--app-fg-muted)] hover:text-[var(--app-fg)]"
            }`}
          >
            <span
              className="h-0.5 w-3"
              style={{
                borderTop: `1.5px dashed ${showRpe ? accentHex : "var(--app-fg-muted)"}`,
              }}
              aria-hidden="true"
            />
            PSE
          </button>
        </div>
      </div>

      {headerTabs ? (
        <div className="mt-3 flex flex-nowrap items-center gap-1 overflow-x-auto border-b border-[var(--app-border)] pb-2.5">
          {headerTabs}
        </div>
      ) : null}

      <div className="mt-3 w-full">
        <svg
          viewBox={`0 0 ${SVG_WIDTH} ${SVG_HEIGHT}`}
          className="h-[190px] w-full"
          preserveAspectRatio="xMidYMid meet"
          role="img"
          aria-label={`Gráfico de evolução de ${title}`}
        >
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
                  style={{ stroke: "var(--app-chart-grid)" }}
                  strokeWidth="1"
                />
                <text
                  x={PAD_LEFT - 8}
                  y={y + 4}
                  textAnchor="end"
                  fontSize="11"
                  style={{ fill: "var(--app-fg-muted)" }}
                  className="font-mono tabular-nums"
                >
                  {unit === "lb" ? Math.round(loadTick) : loadTick.toFixed(0)}
                </text>
                {showRpe ? (
                  <text
                    x={SVG_WIDTH - PAD_RIGHT + 8}
                    y={y + 4}
                    textAnchor="start"
                    fontSize="11"
                    fill={accentHex}
                    fillOpacity="0.85"
                    className="font-mono tabular-nums"
                  >
                    {rpeTick.toFixed(0)}
                  </text>
                ) : null}
              </g>
            );
          })}

          {activeLoadCoord ? (
            <line
              x1={activeLoadCoord.x}
              y1={PAD_TOP}
              x2={activeLoadCoord.x}
              y2={PAD_TOP + PLOT_HEIGHT}
              style={{ stroke: "var(--app-fg-muted)" }}
              strokeOpacity="0.4"
              strokeDasharray="3 3"
              strokeWidth="1"
            />
          ) : null}

          <path
            d={buildAreaPath(loadCoords)}
            style={{ fill: "var(--app-chart-area)" }}
          />

          <polyline
            fill="none"
            style={{ stroke: "var(--app-chart-line)" }}
            strokeWidth="2"
            strokeLinejoin="round"
            strokeLinecap="round"
            points={buildPolyline(loadCoords)}
          />

          {showRpe ? (
            <polyline
              fill="none"
              stroke={accentHex}
              strokeWidth="1.5"
              strokeDasharray="4 4"
              strokeLinejoin="round"
              strokeLinecap="round"
              points={buildPolyline(rpeCoords.filter((pt) => pt.value !== null))}
            />
          ) : null}

          {showRpe
            ? rpeCoords.map((pt, index) => pt.value === null ? null : (
                <rect
                  key={`rpe-${index}`}
                  x={pt.x - (index === safeIndex ? 3.5 : 2.5)}
                  y={pt.y - (index === safeIndex ? 3.5 : 2.5)}
                  width={index === safeIndex ? 7 : 5}
                  height={index === safeIndex ? 7 : 5}
                  rx="1"
                  fill={accentHex}
                />
              ))
            : null}

          {loadCoords.map((pt, index) => {
            const isSelected = index === safeIndex;
            return (
              <circle
                key={`load-${index}`}
                cx={pt.x}
                cy={pt.y}
                r={isSelected ? 4.5 : 3.5}
                style={{
                  fill: isSelected ? accentHex : "var(--app-surface)",
                  stroke: isSelected ? accentHex : "var(--app-chart-line)",
                }}
                strokeWidth="2"
              />
            );
          })}

          {loadCoords.map((pt, index) => {
            const isSelected = index === safeIndex;
            if ((points.length - 1 - index) % labelEvery !== 0) return null;
            return (
              <text
                key={`x-${index}`}
                x={pt.x}
                y={SVG_HEIGHT - 8}
                textAnchor="middle"
                fontSize="11"
                style={{
                  fill: isSelected ? "var(--app-fg)" : "var(--app-fg-muted)",
                }}
                className={`font-mono tabular-nums ${isSelected ? "font-medium" : ""}`}
              >
                {points[index].label}
              </text>
            );
          })}

          {loadCoords.map((pt, index) => {
            const hitWidth = Math.max(stepX, 44);
            const item = points[index];
            return (
              <g
                key={`hit-${index}`}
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

      <div className="mt-2 flex flex-wrap items-center justify-between gap-2 border-t border-[var(--app-border)] pt-3 font-mono text-xs tabular-nums">
        <p className="text-[var(--app-fg)]">
          <span className="font-medium">{activePoint.label}</span>
          {" · "}
          <span>{formatWeight(toUnit(activePoint.loadKg, unit), unit)}</span>
          {formattedDelta ? (
            <span className="text-[var(--app-fg-muted)]"> ({formattedDelta})</span>
          ) : null}
          {showRpe ? (
            <span style={{ color: accentHex }}>
              {" · "}PSE {formatRpe(activePoint.rpe)}
            </span>
          ) : null}
        </p>

        {footerNote ? (
          <p className="text-[var(--app-fg-muted)]">{footerNote}</p>
        ) : null}
      </div>
    </div>
  );
}
