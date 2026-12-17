import { useMemo, useRef, useState } from 'react';
import { fmtClock, fmtDateTime } from './format';

/**
 * 单序列时间折线图（手写 SVG，无第三方图表依赖）。
 *
 * 规范：2px 线宽、≥8px 悬停标记（2px 表面色环）、弱化网格、十字准线 +  tooltip、
 * 末端直接标签（文本用系统墨色而非序列色）、单序列不设图例（标题即标识）。
 * 双指标不同量纲时渲染两个本组件（小倍数），绝不双轴。
 */

export interface StatPoint {
  t: number;
  v: number;
}

interface StatChartProps {
  title: string;
  points: StatPoint[];
  /** 序列色（固定分配：命中率=slot1 蓝，QPS=slot2 橙） */
  color: string;
  formatValue: (v: number) => string;
  height?: number;
}

const W = 640;
const PAD = { left: 48, right: 64, top: 16, bottom: 26 };

function niceMax(max: number): number {
  if (max <= 0) return 1;
  const exp = Math.floor(Math.log10(max));
  const base = Math.pow(10, exp);
  const f = max / base;
  const steps = [1, 1.1, 1.2, 1.4, 1.6, 1.8, 2, 2.5, 3, 4, 5, 6, 8, 10];
  const nice = steps.find((s) => f <= s) ?? 10;
  return nice * base;
}

export default function StatChart({ title, points, color, formatValue, height = 170 }: StatChartProps) {
  const H = height;
  const svgRef = useRef<SVGSVGElement>(null);
  const [hover, setHover] = useState<number | null>(null);

  const sorted = useMemo(() => [...points].sort((a, b) => a.t - b.t), [points]);

  const yMax = useMemo(() => niceMax(Math.max(...sorted.map((p) => p.v), 0) * 1.1), [sorted]);
  const tMin = sorted.length ? sorted[0].t : 0;
  const tMax = sorted.length ? sorted[sorted.length - 1].t : 1;
  const tSpan = Math.max(1, tMax - tMin);

  const x = (t: number) => PAD.left + ((t - tMin) / tSpan) * (W - PAD.left - PAD.right);
  const y = (v: number) => H - PAD.bottom - (v / yMax) * (H - PAD.top - PAD.bottom);

  const path = useMemo(() => {
    if (!sorted.length) return '';
    return sorted.map((p, i) => `${i === 0 ? 'M' : 'L'}${x(p.t).toFixed(1)},${y(p.v).toFixed(1)}`).join(' ');
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [sorted, yMax, tMin, tSpan, H]);

  const onMove = (e: React.MouseEvent<SVGSVGElement>) => {
    if (!sorted.length || !svgRef.current) return;
    const rect = svgRef.current.getBoundingClientRect();
    const px = ((e.clientX - rect.left) / rect.width) * W;
    let best = 0;
    let bestDist = Infinity;
    sorted.forEach((p, i) => {
      const d = Math.abs(x(p.t) - px);
      if (d < bestDist) {
        bestDist = d;
        best = i;
      }
    });
    setHover(best);
  };

  const gridLines = [0.25, 0.5, 0.75, 1];
  const last = sorted.length ? sorted[sorted.length - 1] : null;
  const hoverPoint = hover !== null ? sorted[hover] : null;

  return (
    <div style={{ position: 'relative' }}>
      <div style={{ fontSize: 13, color: '#666666', marginBottom: 4 }}>{title}</div>
      {sorted.length === 0 ? (
        <div
          style={{
            height: H,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            color: '#666666',
            fontSize: 13,
            background: '#ffffff',
            border: '1px solid #e7e7e7',
            borderRadius: 8,
          }}
        >
          暂无数据
        </div>
      ) : (
        <svg
          ref={svgRef}
          viewBox={`0 0 ${W} ${H}`}
          style={{ width: '100%', display: 'block', background: '#ffffff' }}
          onMouseMove={onMove}
          onMouseLeave={() => setHover(null)}
          role="img"
          aria-label={`${title}趋势图`}
        >
          {/* 弱化网格 */}
          {gridLines.map((f) => (
            <line
              key={f}
              x1={PAD.left}
              x2={W - PAD.right}
              y1={y(yMax * f)}
              y2={y(yMax * f)}
              stroke="#e7e7e7"
              strokeWidth={1}
            />
          ))}
          {/* y 轴刻度 */}
          {[0, 0.5, 1].map((f) => (
            <text
              key={f}
              x={PAD.left - 6}
              y={y(yMax * f) + 4}
              textAnchor="end"
              fontSize={11}
              fill="#666666"
              style={{ fontVariantNumeric: 'tabular-nums' }}
            >
              {formatValue(yMax * f)}
            </text>
          ))}
          {/* 基线 */}
          <line
            x1={PAD.left}
            x2={W - PAD.right}
            y1={H - PAD.bottom}
            y2={H - PAD.bottom}
            stroke="#c2c2c2"
            strokeWidth={1}
          />
          {/* x 轴时间刻度 */}
          {[tMin, tMin + tSpan / 2, tMax].map((t, i) => (
            <text
              key={i}
              x={x(t)}
              y={H - 8}
              textAnchor={i === 0 ? 'start' : i === 2 ? 'end' : 'middle'}
              fontSize={11}
              fill="#666666"
              style={{ fontVariantNumeric: 'tabular-nums' }}
            >
              {tSpan > 12 * 3600 * 1000 ? fmtDateTime(t) : fmtClock(t)}
            </text>
          ))}
          {/* 数据线：2px */}
          <path d={path} fill="none" stroke={color} strokeWidth={2} strokeLinejoin="round" />
          {/* 末端直接标签：文本用系统墨色 */}
          {last && (
            <text
              x={x(last.t) + 8}
              y={y(last.v) + 4}
              fontSize={11}
              fill="#191919"
              style={{ fontVariantNumeric: 'tabular-nums' }}
            >
              {formatValue(last.v)}
            </text>
          )}
          {/* 悬停十字准线 + 8px 标记（2px 表面色环） */}
          {hoverPoint && (
            <>
              <line
                x1={x(hoverPoint.t)}
                x2={x(hoverPoint.t)}
                y1={PAD.top}
                y2={H - PAD.bottom}
                stroke="#c2c2c2"
                strokeWidth={1}
                strokeDasharray="3 3"
              />
              <circle cx={x(hoverPoint.t)} cy={y(hoverPoint.v)} r={4} fill={color} stroke="#ffffff" strokeWidth={2} />
            </>
          )}
        </svg>
      )}
      {/* tooltip */}
      {hoverPoint && (
        <div
          style={{
            position: 'absolute',
            left: `${(x(hoverPoint.t) / W) * 100}%`,
            top: 0,
            transform: 'translateX(-50%)',
            background: '#191919',
            color: '#efefef',
            fontSize: 12,
            padding: '4px 8px',
            borderRadius: 6,
            pointerEvents: 'none',
            whiteSpace: 'nowrap',
            fontVariantNumeric: 'tabular-nums',
          }}
        >
          {fmtDateTime(hoverPoint.t)} · {formatValue(hoverPoint.v)}
        </div>
      )}
    </div>
  );
}
