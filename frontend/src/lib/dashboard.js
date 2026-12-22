// Business dashboard figures, computed only from GET /api/places/{id}/patterns.
// Every function returns null when the data is not there: the UI then says so.

export const DAY_ORDER = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];
export const DAY_SHORT = { MONDAY: 'Mon', TUESDAY: 'Tue', WEDNESDAY: 'Wed', THURSDAY: 'Thu', FRIDAY: 'Fri', SATURDAY: 'Sat', SUNDAY: 'Sun' };
export const DAY_LONG = { MONDAY: 'Monday', TUESDAY: 'Tuesday', WEDNESDAY: 'Wednesday', THURSDAY: 'Thursday', FRIDAY: 'Friday', SATURDAY: 'Saturday', SUNDAY: 'Sunday' };

/** Score 0 (Empty) .. 4 (Packed) -> occupancy index 0..100 %. It is not a share of capacity. */
export const toPercent = (score) => Math.round((score / 4) * 100);

const mean = (values) => values.reduce((sum, v) => sum + v, 0) / values.length;

/** A slot has data when the backend gave it a typical level (confidence above NONE). */
const hasData = (hour) => hour.typicalLevel != null && hour.score != null;

/** The days of the pattern in Monday..Sunday order. */
function orderedDays(pattern) {
  const byDay = new Map((pattern?.days || []).map((d) => [d.day, d]));
  return DAY_ORDER.filter((day) => byDay.has(day)).map((day) => byDay.get(day));
}

/** "5 PM", "12 AM". */
export function formatHour(hour) {
  const h = ((hour % 24) + 24) % 24;
  const h12 = h % 12 === 0 ? 12 : h % 12;
  return `${h12} ${h < 12 ? 'AM' : 'PM'}`;
}

/** "5–7 PM", "11 AM–1 PM": from the start hour to the end hour (exclusive). */
export function formatWindow(start, end) {
  const a = formatHour(start);
  const b = formatHour(end);
  const [aNum, aSuffix] = a.split(' ');
  const [bNum, bSuffix] = b.split(' ');
  return aSuffix === bSuffix ? `${aNum}–${bNum} ${bSuffix}` : `${a}–${b}`;
}

/** All slots with data, flattened: [{ day, hour, score, level, confidence, reportCount }]. */
export function slotsWithData(pattern) {
  return orderedDays(pattern).flatMap((d) =>
    d.hours.filter(hasData).map((h) => ({
      day: d.day,
      hour: h.hour,
      score: h.score,
      level: h.typicalLevel,
      confidence: h.confidence,
      reportCount: h.reportCount,
    })),
  );
}

/** Average occupancy over the hours with data (closed hours have no reports and are left out). */
export function averageOccupancy(pattern) {
  const slots = slotsWithData(pattern);
  if (slots.length === 0) return null;
  const score = mean(slots.map((s) => s.score));
  return { score, percent: toPercent(score), slotCount: slots.length };
}

/** Typical score of each hour of the day, averaged over the days that have data for it. */
export function hourProfile(pattern) {
  const days = orderedDays(pattern);
  return Array.from({ length: 24 }, (_, hour) => {
    const scores = days.map((d) => d.hours.find((h) => h.hour === hour)).filter((h) => h && hasData(h)).map((h) => h.score);
    return { hour, score: scores.length ? mean(scores) : null, dayCount: scores.length };
  });
}

/**
 * Busiest window of `size` consecutive hours with data in an hour profile.
 * Falls back to a single hour when no such window exists.
 */
function busiestWindow(profile, size = 2) {
  let best = null;
  for (let start = 0; start + size <= 24; start++) {
    const hours = profile.slice(start, start + size);
    if (hours.some((h) => h.score == null)) continue;
    const score = mean(hours.map((h) => h.score));
    if (!best || score > best.score) best = { start, end: start + size, score };
  }
  if (best || size === 1) return best;
  return busiestWindow(profile, 1);
}

/** Peak hours over a typical day, e.g. { start: 17, end: 19, label: '5–7 PM' }. */
export function peakHours(pattern) {
  const window = busiestWindow(hourProfile(pattern));
  return window && { ...window, percent: toPercent(window.score), label: formatWindow(window.start, window.end) };
}

/** Day with the highest average occupancy over its hours with data. */
export function busiestDay(pattern) {
  let best = null;
  for (const d of orderedDays(pattern)) {
    const scores = d.hours.filter(hasData).map((h) => h.score);
    if (scores.length === 0) continue;
    const score = mean(scores);
    if (!best || score > best.score) best = { day: d.day, score, percent: toPercent(score) };
  }
  return best && { ...best, short: DAY_SHORT[best.day], long: DAY_LONG[best.day] };
}

/** Peak window inside one given day (for "Busiest time is 5–7 PM on Fridays"). */
export function peakOfDay(pattern, day) {
  const d = orderedDays(pattern).find((x) => x.day === day);
  if (!d) return null;
  const profile = Array.from({ length: 24 }, (_, hour) => {
    const h = d.hours.find((x) => x.hour === hour);
    return { hour, score: h && hasData(h) ? h.score : null };
  });
  const window = busiestWindow(profile);
  return window && { ...window, percent: toPercent(window.score), label: formatWindow(window.start, window.end) };
}

/** Calmest slot of the week among the hours with data (earliest one on a tie). */
export function calmestSlot(pattern) {
  let best = null;
  for (const s of slotsWithData(pattern)) {
    if (!best || s.score < best.score) best = s;
  }
  return best && { ...best, percent: toPercent(best.score), label: `${DAY_SHORT[best.day]} ${formatHour(best.hour)}` };
}

/**
 * One point per hour of the week for the trend chart (Mon 0h .. Sun 23h).
 * percent is null for hours without data so the line shows a gap, not a made-up value.
 * With openHoursOnly, hours that have no data on any day (the night, when the place is
 * closed) are left out, so the week reads as one line.
 */
export function weekSeries(pattern, { openHoursOnly = false } = {}) {
  const days = orderedDays(pattern);
  const open = new Set(days.flatMap((d) => d.hours.filter(hasData).map((h) => h.hour)));
  return days.flatMap((d) =>
    d.hours.filter((h) => !openHoursOnly || open.has(h.hour)).map((h) => ({
      key: `${d.day}-${h.hour}`,
      day: d.day,
      hour: h.hour,
      label: `${DAY_SHORT[d.day]} ${formatHour(h.hour)}`,
      percent: hasData(h) ? toPercent(h.score) : null,
      level: h.typicalLevel,
      confidence: h.confidence,
      reportCount: h.reportCount,
    })),
  );
}

/** Busiest single slot of the week (earliest one on a tie), to highlight on the trend chart. */
export function busiestSlot(pattern) {
  let best = null;
  for (const s of slotsWithData(pattern)) {
    if (!best || s.score > best.score) best = s;
  }
  return best && { ...best, percent: toPercent(best.score), label: `${DAY_SHORT[best.day]} ${formatHour(best.hour)}` };
}
