import { describe, expect, it } from 'vitest';
import { currentStatus, formatAgo, hourLabel } from './occupancy.js';

const hour = (predictedLevel, confidence = 'MEDIUM') => ({
  start: '2026-12-22T15:00:00+01:00',
  predictedLevel,
  confidence: predictedLevel ? confidence : 'NONE',
});

describe('currentStatus', () => {
  it('uses a recent real report first', () => {
    const forecast = {
      observed: { occupancyLevel: 'BUSY', minutesAgo: 12 },
      forecast: [hour('LOW')],
    };
    expect(currentStatus(forecast)).toEqual({ kind: 'observed', level: 'BUSY', minutesAgo: 12 });
  });

  it('falls back to the prediction when the last report is too old', () => {
    const forecast = {
      observed: { occupancyLevel: 'PACKED', minutesAgo: 180 },
      forecast: [hour('LOW', 'HIGH')],
    };
    expect(currentStatus(forecast)).toEqual({ kind: 'predicted', level: 'LOW', confidence: 'HIGH' });
  });

  it('says nothing when there is neither a recent report nor a prediction', () => {
    expect(currentStatus({ observed: null, forecast: [hour(null)] })).toEqual({ kind: 'none' });
    expect(currentStatus({ observed: { occupancyLevel: 'BUSY', minutesAgo: 600 }, forecast: [] }))
      .toEqual({ kind: 'none' });
    expect(currentStatus(undefined)).toEqual({ kind: 'none' });
  });
});

describe('formatAgo', () => {
  it('formats minutes, hours and days', () => {
    expect(formatAgo(0)).toBe('just now');
    expect(formatAgo(12)).toBe('12 min ago');
    expect(formatAgo(150)).toBe('2 h ago');
    expect(formatAgo(1440)).toBe('1 day ago');
    expect(formatAgo(4000)).toBe('2 days ago');
  });
});

describe('hourLabel', () => {
  it('keeps the hour of the place time zone', () => {
    expect(hourLabel('2026-12-22T00:00:00+01:00')).toBe('12am');
    expect(hourLabel('2026-12-22T09:00:00+01:00')).toBe('9am');
    expect(hourLabel('2026-12-22T12:00:00+01:00')).toBe('12pm');
    expect(hourLabel('2026-12-22T21:00:00+01:00')).toBe('9pm');
  });
});
