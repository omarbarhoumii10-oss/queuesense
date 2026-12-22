import { Area, AreaChart, CartesianGrid, ReferenceDot, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { CONFIDENCE_LABELS, LEVELS } from '../../lib/occupancy.js';
import { DAY_SHORT } from '../../lib/dashboard.js';

const BLUE = '#2563EB';

function TrendTooltip({ active, payload }) {
  const point = payload?.[0]?.payload;
  if (!active || !point) return null;
  if (point.percent == null) {
    return (
      <div className="chart-tooltip">
        <strong>{point.label}</strong>
        <span>No data for this hour</span>
      </div>
    );
  }
  return (
    <div className="chart-tooltip">
      <strong>
        {point.percent}% · {point.label}
      </strong>
      <span>
        Usually {LEVELS[point.level].label.toLowerCase()} · {CONFIDENCE_LABELS[point.confidence].toLowerCase()}
      </span>
    </div>
  );
}

/** Typical occupancy across the week, one point per hour. Hours without data leave a gap. */
export default function TrendChart({ series, peak }) {
  // One tick per day, in the middle of its open hours
  const ticks = [...new Set(series.map((p) => p.day))].map((day) => {
    const points = series.filter((p) => p.day === day);
    return points[Math.floor(points.length / 2)].key;
  });
  const peakPoint = peak && series.find((p) => p.day === peak.day && p.hour === peak.hour);

  return (
    <ResponsiveContainer width="100%" height={240}>
      <AreaChart data={series} margin={{ top: 28, right: 12, bottom: 0, left: -12 }}>
        <defs>
          <linearGradient id="trendFill" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor={BLUE} stopOpacity={0.2} />
            <stop offset="100%" stopColor={BLUE} stopOpacity={0.02} />
          </linearGradient>
        </defs>
        <CartesianGrid vertical={false} stroke="#EEF2F7" />
        <XAxis
          dataKey="key"
          ticks={ticks}
          tickFormatter={(key) => DAY_SHORT[key.split('-')[0]]}
          tickLine={false}
          axisLine={false}
          tick={{ fontSize: 12, fill: '#6B7280' }}
        />
        <YAxis
          domain={[0, 100]}
          ticks={[0, 25, 50, 75, 100]}
          tickFormatter={(v) => `${v}%`}
          tickLine={false}
          axisLine={false}
          tick={{ fontSize: 12, fill: '#6B7280' }}
        />
        <Tooltip content={<TrendTooltip />} cursor={{ stroke: '#CBD5E1', strokeDasharray: '4 4' }} />
        <Area
          type="monotone"
          dataKey="percent"
          stroke={BLUE}
          strokeWidth={2}
          fill="url(#trendFill)"
          connectNulls={false}
          dot={false}
          activeDot={{ r: 4, fill: '#fff', stroke: BLUE, strokeWidth: 2 }}
          isAnimationActive={false}
        />
        {peakPoint && (
          <ReferenceDot
            x={peakPoint.key}
            y={peakPoint.percent}
            r={5}
            fill={BLUE}
            stroke="#fff"
            strokeWidth={2}
            label={{ value: `${peakPoint.percent}% · ${peakPoint.label}`, position: 'top', className: 'trend-peak-label' }}
          />
        )}
      </AreaChart>
    </ResponsiveContainer>
  );
}
