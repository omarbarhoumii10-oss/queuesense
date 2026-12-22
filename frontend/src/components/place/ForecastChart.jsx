import {
  Area,
  AreaChart,
  CartesianGrid,
  ReferenceDot,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { CONFIDENCE_LABELS, LEVELS, hourLabel } from '../../lib/occupancy.js';

const BLUE = '#2563EB';

function ChartTooltip({ active, payload }) {
  if (!active || !payload?.length) return null;
  const point = payload[0].payload;
  return (
    <div className="chart-tooltip">
      <strong>{point.level ? LEVELS[point.level].label : 'No prediction'}</strong>
      <span>{point.label}</span>
      {point.level && <span className="chart-tooltip__meta">Predicted · {CONFIDENCE_LABELS[point.confidence]}</span>}
    </div>
  );
}

/** Small "Best time" bubble drawn above the best hour, like the callout in the design reference. */
function BestTimeLabel({ viewBox, align }) {
  if (!viewBox) return null;
  const { x, y } = viewBox;
  const width = 68;
  // Keep the bubble inside the chart when the best hour is the first or the last one
  const left = align === 'start' ? x - 8 : align === 'end' ? x - width + 8 : x - width / 2;
  return (
    <g>
      <rect x={left} y={y - 36} width={width} height={24} rx={6} fill="#fff" stroke="#E5E7EB" />
      <text x={left + width / 2} y={y - 20} textAnchor="middle" fontSize={11} fontWeight={600} fill="#111827">
        Best time
      </text>
    </g>
  );
}

/**
 * Predicted occupancy for the next hours. Hours without enough data are left as gaps:
 * the line is never drawn through values the API did not give.
 */
export default function ForecastChart({ hours, bestStart }) {
  const data = hours.map((h) => ({
    label: hourLabel(h.start),
    start: h.start,
    score: h.score,
    level: h.predictedLevel,
    confidence: h.confidence,
  }));
  const bestIndex = data.findIndex((d) => d.start === bestStart);
  const best = bestIndex >= 0 ? data[bestIndex] : null;
  const bestAlign = bestIndex <= 0 ? 'start' : bestIndex >= data.length - 1 ? 'end' : 'middle';

  return (
    <div className="forecast-chart" role="img" aria-label="Predicted occupancy for the next hours">
      <ResponsiveContainer width="100%" height={180}>
        <AreaChart data={data} margin={{ top: 40, right: 12, bottom: 0, left: 12 }}>
          <defs>
            <linearGradient id="forecastFill" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stopColor={BLUE} stopOpacity={0.22} />
              <stop offset="100%" stopColor={BLUE} stopOpacity={0.02} />
            </linearGradient>
          </defs>
          <CartesianGrid vertical={false} stroke="#F1F5F9" />
          <XAxis
            dataKey="label"
            tickLine={false}
            axisLine={false}
            interval={1}
            tick={{ fontSize: 12, fill: '#9CA3AF' }}
            dy={6}
          />
          <YAxis hide domain={[0, 4]} />
          <Tooltip content={<ChartTooltip />} cursor={{ stroke: '#CBD5E1', strokeDasharray: '4 4' }} />
          <Area
            type="monotone"
            dataKey="score"
            stroke={BLUE}
            strokeWidth={2.5}
            fill="url(#forecastFill)"
            connectNulls={false}
            dot={{ r: 3.5, fill: '#fff', stroke: BLUE, strokeWidth: 2 }}
            activeDot={{ r: 5, fill: BLUE, stroke: '#fff', strokeWidth: 2 }}
            isAnimationActive={false}
          />
          {best && (
            <ReferenceDot
              x={best.label}
              y={best.score}
              r={6}
              fill={BLUE}
              stroke="#fff"
              strokeWidth={2}
              label={<BestTimeLabel align={bestAlign} />}
            />
          )}
        </AreaChart>
      </ResponsiveContainer>
    </div>
  );
}
