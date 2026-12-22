// Occupancy levels, colors and the rules that decide what the UI is allowed to claim.

export const LEVELS = {
  EMPTY: { label: 'Empty', crowd: 'Empty', color: '#16A36A', tint: '#ECFDF3' },
  LOW: { label: 'Low', crowd: 'Low crowd', color: '#84CC16', tint: '#F3FBE4' },
  MODERATE: { label: 'Moderate', crowd: 'Moderate crowd', color: '#F59E0B', tint: '#FFF8EB' },
  BUSY: { label: 'Busy', crowd: 'Busy', color: '#EF4444', tint: '#FEF2F2' },
  PACKED: { label: 'Packed', crowd: 'Packed', color: '#991B1B', tint: '#FBEFEF' },
};

export const LEVEL_ORDER = ['EMPTY', 'LOW', 'MODERATE', 'BUSY', 'PACKED'];

export const NO_DATA_COLOR = '#94A3B8';
export const SELECTED_COLOR = '#2563EB';

/** A real report older than this is no longer "what is happening now". */
export const RECENT_MINUTES = 60;

export const CONFIDENCE_LABELS = {
  NONE: 'Not enough data',
  LOW: 'Low confidence',
  MEDIUM: 'Medium confidence',
  HIGH: 'High confidence',
};

/**
 * What the UI may say about a place right now, from its forecast response.
 *  - "observed":  a real report from the last hour
 *  - "predicted": no recent report, but history gives a typical level for this hour
 *  - "none":      nothing reliable: show "No recent updates", never a made-up value
 */
export function currentStatus(forecast) {
  if (!forecast) {
    return { kind: 'none' };
  }
  const observed = forecast.observed;
  if (observed && observed.minutesAgo <= RECENT_MINUTES) {
    return { kind: 'observed', level: observed.occupancyLevel, minutesAgo: observed.minutesAgo };
  }
  const thisHour = forecast.forecast?.[0];
  if (thisHour?.predictedLevel) {
    return { kind: 'predicted', level: thisHour.predictedLevel, confidence: thisHour.confidence };
  }
  return { kind: 'none' };
}

/** "just now", "12 min ago", "3 h ago", "2 days ago". */
export function formatAgo(minutes) {
  if (minutes < 1) return 'just now';
  if (minutes < 60) return `${minutes} min ago`;
  const hours = Math.floor(minutes / 60);
  if (hours < 24) return `${hours} h ago`;
  const days = Math.floor(hours / 24);
  return days === 1 ? '1 day ago' : `${days} days ago`;
}

/**
 * "3pm" from "2026-12-22T15:00:00+01:00".
 * Reads the hour from the string itself: it is already in the place's time zone,
 * and new Date() would convert it to the browser's.
 */
export function hourLabel(isoWithOffset) {
  const hour = Number(isoWithOffset.slice(11, 13));
  const suffix = hour < 12 ? 'am' : 'pm';
  const h12 = hour % 12 === 0 ? 12 : hour % 12;
  return `${h12}${suffix}`;
}
