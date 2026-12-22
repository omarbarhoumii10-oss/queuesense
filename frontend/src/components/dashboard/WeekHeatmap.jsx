import { CONFIDENCE_LABELS, LEVELS } from '../../lib/occupancy.js';
import { DAY_LONG, DAY_ORDER, DAY_SHORT, formatHour } from '../../lib/dashboard.js';

/** Typical level for each day x hour. Only the hours that have data on some day are shown. */
export default function WeekHeatmap({ pattern }) {
  const byDay = new Map(pattern.days.map((d) => [d.day, d]));
  const hoursWithData = new Set(
    pattern.days.flatMap((d) => d.hours.filter((h) => h.typicalLevel).map((h) => h.hour)),
  );
  if (hoursWithData.size === 0) return null;
  const first = Math.min(...hoursWithData);
  const last = Math.max(...hoursWithData);
  const hours = Array.from({ length: last - first + 1 }, (_, i) => first + i);

  return (
    <div className="heatmap" style={{ '--cols': hours.length }}>
      <span />
      {hours.map((hour) => (
        <span key={hour} className="heatmap__hour">
          {hour % 2 === first % 2 ? formatHour(hour).replace(' ', '') : ''}
        </span>
      ))}
      {DAY_ORDER.map((day) => (
        <Row key={day} day={day} hours={hours} data={byDay.get(day)} />
      ))}
    </div>
  );
}

function Row({ day, hours, data }) {
  return (
    <>
      <span className="heatmap__day">{DAY_SHORT[day]}</span>
      {hours.map((hour) => {
        const slot = data?.hours.find((h) => h.hour === hour);
        const level = slot?.typicalLevel;
        const title = level
          ? `${DAY_LONG[day]} ${formatHour(hour)}: usually ${LEVELS[level].label.toLowerCase()} (${CONFIDENCE_LABELS[slot.confidence].toLowerCase()}, ${slot.reportCount} reports)`
          : `${DAY_LONG[day]} ${formatHour(hour)}: no data`;
        return (
          <span
            key={hour}
            className={`heatmap__cell${level ? '' : ' heatmap__cell--empty'}`}
            style={level ? { background: LEVELS[level].color, opacity: slot.confidence === 'LOW' ? 0.55 : 1 } : undefined}
            title={title}
            aria-label={title}
          />
        );
      })}
    </>
  );
}
