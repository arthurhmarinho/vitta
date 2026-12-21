"use client";

import { useEffect, useState, type ReactNode } from "react";

export type LoadRpePoint = {
  label: string;
  loadKg: number;
  rpe: number;
};

type LoadRpeChartProps = {
  title: string;
  points: LoadRpePoint[];
  unit?: "kg" | "lb";
  accent?: "orange" | "blue";
  summaryDelta?: string;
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
  points,
  unit = "kg",
  accent = "orange",
  summaryDelta,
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

  const gridTicks = [0, 0.5, 1];
  const activeLoadCoord = loadCoords[safeIndex];

  const deltaFromPrev =
    activePoint && prevPoint
      ? toUnit(activePoint.loadKg, unit) - toUnit(prevPoint.loadKg, unit)
      : null;

  const formattedDelta =
    deltaFromPrev === null
      ? null
      : deltaFromPrev === 0
        ? "0,0"
        : `${deltaFromPrev > 0 ? "+" : ""}${
            unit === "lb"
              ? `${Math.round(deltaFromPrev)} lb`
              : `${deltaFromPrev.toFixed(1).replace(".", ",")} kg`
          }`;

  return (
    <div className="rounded-xl border border-vitta-ink/10 bg-white p-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-baseline gap-2.5">
          <h2 className="text-sm font-semibold text-vitta-ink">{title}</h2>
          {comparison ? (
            <span className="font-mono text-xs text-vitta-ink/55 tabular-nums">
              {comparison}
            </span>
          ) : null}
          {summaryDelta ? (
            <span className="rounded-md bg-emerald-500/10 px-2 py-0.5 font-mono text-xs font-medium text-emerald-700 tabular-nums">
              {summaryDelta}
            </span>
          ) : null}
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => setShowRpe((prev) => !prev)}
            aria-pressed={showRpe}
            className={`inline-flex h-7 items-center gap-1.5 whitespace-nowrap rounded-md border px-2.5 font-mono text-xs font-medium transition-colors focus:outline-none focus-visible:ring-2 focus-visible:ring-vitta-ink/20 ${
              showRpe
                ? "border-vitta-ink/15 bg-vitta-ink/[0.04] text-vitta-ink"
                : "border-vitta-ink/10 bg-white text-vitta-ink/45 hover:text-vitta-ink/70"
            }`}
          >
            <span
              className="h-0.5 w-3"
              style={{
                borderTop: `1.5px dashed ${showRpe ? accentHex : "#14110F40"}`,
              }}
              aria-hidden="true"
            />
            PSE
          </button>
        </div>
      </div>

      {headerTabs ? (
        <div className="mt-3 flex flex-nowrap items-center gap-1 overflow-x-auto border-b border-vitta-ink/10 pb-2.5">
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
                  stroke="#14110F"
                  strokeOpacity={ratio === 0 ? 0.14 : 0.08}
                  strokeWidth="1"
                />
                <text
                  x={PAD_LEFT - 8}
                  y={y + 4}
                  textAnchor="end"
                  fontSize="11"
                  className="fill-vitta-ink/45 font-mono tabular-nums"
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
                    fillOpacity="0.75"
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
              stroke="#14110F"
              strokeOpacity="0.16"
              strokeDasharray="3 3"
              strokeWidth="1"
            />
          ) : null}

          <path d={buildAreaPath(loadCoords)} fill="#14110F" fillOpacity="0.05" />

          <polyline
            fill="none"
            stroke="#14110F"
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
              points={buildPolyline(rpeCoords)}
            />
          ) : null}

          {showRpe
            ? rpeCoords.map((pt, index) => (
                <rect
                  key={`rpe-${points[index].label}`}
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
                key={`load-${points[index].label}`}
                cx={pt.x}
                cy={pt.y}
                r={isSelected ? 4.5 : 3.5}
                fill={isSelected ? accentHex : "#FFFFFF"}
                stroke={isSelected ? accentHex : "#14110F"}
                strokeWidth="2"
              />
            );
          })}

          {loadCoords.map((pt, index) => {
            const isSelected = index === safeIndex;
            return (
              <text
                key={`x-${points[index].label}`}
                x={pt.x}
                y={SVG_HEIGHT - 8}
                textAnchor="middle"
                fontSize="11"
                className={`font-mono tabular-nums ${
                  isSelected ? "fill-vitta-ink font-medium" : "fill-vitta-ink/45"
                }`}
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

      <div className="mt-2 flex flex-wrap items-center justify-between gap-2 border-t border-vitta-ink/10 pt-3 font-mono text-xs tabular-nums">
        <p className="text-vitta-ink/80">
          <span className="font-medium text-vitta-ink">{activePoint.label}</span>
          {" · "}
          <span>{formatWeight(toUnit(activePoint.loadKg, unit), unit)}</span>
          {formattedDelta ? (
            <span className="text-vitta-ink/50"> ({formattedDelta})</span>
          ) : null}
          {showRpe ? (
            <span style={{ color: accentHex }}>
              {" · "}PSE {formatRpe(activePoint.rpe)}
            </span>
          ) : null}
        </p>

        {footerNote ? (
          <p className="text-vitta-ink/55">{footerNote}</p>
        ) : null}
      </div>
    </div>
  );
}
