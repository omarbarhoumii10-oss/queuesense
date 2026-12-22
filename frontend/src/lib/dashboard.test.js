import { describe, expect, it } from 'vitest';
import {
  averageOccupancy,
  busiestDay,
  busiestSlot,
  calmestSlot,
  formatHour,
  formatWindow,
  peakHours,
  peakOfDay,
  toPercent,
  weekSeries,
} from './dashboard.js';

const LEVEL_OF = ['EMPTY', 'LOW', 'MODERATE', 'BUSY', 'PACKED'];

/** Builds a pattern response; `scores` maps day -> { hour: score }. Other hours have no data. */
function pattern(scores) {
  const days = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];
  return {
    placeId: 1,
    timezone: 'Africa/Tunis',
    historyConfidence: 'HIGH',
    historyReportCount: 500,
    days: days.map((day) => ({
      day,
      hours: Array.from({ length: 24 }, (_, hour) => {
        const score = scores[day]?.[hour];
        return score == null
          ? { hour, typicalLevel: null, score: null, confidence: 'NONE', reportCount: 0 }
          : { hour, typicalLevel: LEVEL_OF[Math.round(score)], score, confidence: 'HIGH', reportCount: 12 };
      }),
    })),
  };
}

const EMPTY_PATTERN = pattern({});

// Friday 17-19h is the clear peak, Tuesday 10h the calmest slot
const SAMPLE = pattern({
  MONDAY: { 9: 1, 10: 1, 17: 2, 18: 2 },
  TUESDAY: { 9: 1, 10: 0, 17: 2, 18: 2 },
  FRIDAY: { 9: 2, 10: 2, 17: 4, 18: 3.5 },
});

describe('formatting', () => {
  it('formats hours and windows', () => {
    expect(formatHour(0)).toBe('12 AM');
    expect(formatHour(17)).toBe('5 PM');
    expect(formatWindow(17, 19)).toBe('5–7 PM');
    expect(formatWindow(11, 13)).toBe('11 AM–1 PM');
  });

  it('maps the 0..4 score to a 0..100 index', () => {
    expect(toPercent(0)).toBe(0);
    expect(toPercent(2)).toBe(50);
    expect(toPercent(4)).toBe(100);
  });
});

describe('with no data', () => {
  it('returns null instead of inventing figures', () => {
    expect(averageOccupancy(EMPTY_PATTERN)).toBeNull();
    expect(peakHours(EMPTY_PATTERN)).toBeNull();
    expect(busiestDay(EMPTY_PATTERN)).toBeNull();
    expect(calmestSlot(EMPTY_PATTERN)).toBeNull();
    expect(busiestSlot(EMPTY_PATTERN)).toBeNull();
    expect(peakOfDay(EMPTY_PATTERN, 'FRIDAY')).toBeNull();
  });

  it('also works with a missing pattern', () => {
    expect(averageOccupancy(null)).toBeNull();
    expect(weekSeries(undefined)).toEqual([]);
  });
});

describe('KPIs', () => {
  it('averages only the hours with data', () => {
    // 12 slots: (1+1+2+2) + (1+0+2+2) + (2+2+4+3.5) = 22.5 -> 1.875
    expect(averageOccupancy(SAMPLE)).toEqual({ score: 1.875, percent: 47, slotCount: 12 });
  });

  it('finds the busiest two-hour window of a typical day', () => {
    const peak = peakHours(SAMPLE);
    expect(peak.start).toBe(17);
    expect(peak.end).toBe(19);
    expect(peak.label).toBe('5–7 PM');
  });

  it('falls back to a single hour when no two consecutive hours have data', () => {
    const peak = peakHours(pattern({ MONDAY: { 8: 1, 14: 3 } }));
    expect(peak.label).toBe('2–3 PM');
  });

  it('finds the busiest day', () => {
    expect(busiestDay(SAMPLE)).toMatchObject({ day: 'FRIDAY', short: 'Fri', long: 'Friday' });
  });

  it('finds the peak inside one day', () => {
    expect(peakOfDay(SAMPLE, 'FRIDAY').label).toBe('5–7 PM');
  });

  it('finds the calmest slot (earliest on a tie)', () => {
    expect(calmestSlot(SAMPLE)).toMatchObject({ day: 'TUESDAY', hour: 10, label: 'Tue 10 AM' });
    expect(calmestSlot(pattern({ MONDAY: { 9: 1 }, TUESDAY: { 9: 1 } })).day).toBe('MONDAY');
  });
});

describe('busiestSlot', () => {
  it('finds the single busiest hour of the week', () => {
    expect(busiestSlot(SAMPLE)).toMatchObject({ day: 'FRIDAY', hour: 17, percent: 100, label: 'Fri 5 PM' });
  });
});

describe('weekSeries', () => {
  it('has one point per hour of the week, with gaps where there is no data', () => {
    const series = weekSeries(SAMPLE);
    expect(series).toHaveLength(7 * 24);
    expect(series[0]).toMatchObject({ day: 'MONDAY', hour: 0, percent: null });
    expect(series[17]).toMatchObject({ day: 'MONDAY', hour: 17, percent: 50, label: 'Mon 5 PM' });
  });

  it('can leave out the hours that have no data on any day', () => {
    const series = weekSeries(SAMPLE, { openHoursOnly: true });
    // Hours 9, 10, 17, 18 on each of the 7 days
    expect(series).toHaveLength(7 * 4);
    // Wednesday has no data at all: its points are gaps, not zeros
    expect(series.filter((p) => p.day === 'WEDNESDAY').every((p) => p.percent === null)).toBe(true);
  });

  it('keeps Monday-to-Sunday order whatever the order of the response', () => {
    const shuffled = { ...SAMPLE, days: [...SAMPLE.days].reverse() };
    expect(weekSeries(shuffled)[0].day).toBe('MONDAY');
  });
});
