import { describe, expect, it } from 'vitest';
import { applyReport, initialReportState, isValidLevel, reportReducer, withObservedReport } from './report.js';

const NOW = Date.parse('2026-12-22T14:30:00Z');
const savedReport = {
  id: 42,
  placeId: 1,
  occupancyLevel: 'BUSY',
  createdAt: '2026-12-22T14:30:00Z',
  source: 'USER',
};

const run = (actions, state = initialReportState) => actions.reduce(reportReducer, state);

describe('isValidLevel', () => {
  it('accepts only the five API levels', () => {
    expect(['EMPTY', 'LOW', 'MODERATE', 'BUSY', 'PACKED'].every(isValidLevel)).toBe(true);
    expect(isValidLevel('CROWDED')).toBe(false);
    expect(isValidLevel(null)).toBe(false);
  });
});

describe('reportReducer', () => {
  it('cannot submit before a level is chosen', () => {
    expect(run([{ type: 'submit' }]).phase).toBe('choosing');
  });

  it('goes choosing -> submitting -> success', () => {
    const state = run([
      { type: 'select', level: 'LOW' },
      { type: 'submit' },
      { type: 'success', report: savedReport },
    ]);
    expect(state.phase).toBe('success');
    expect(state.level).toBe('LOW');
    expect(state.report).toBe(savedReport);
  });

  it('ignores clicks while the report is being sent (no double submit)', () => {
    const submitting = run([{ type: 'select', level: 'LOW' }, { type: 'submit' }]);
    expect(reportReducer(submitting, { type: 'submit' })).toBe(submitting);
    expect(reportReducer(submitting, { type: 'select', level: 'PACKED' })).toBe(submitting);
  });

  it('keeps the chosen level after an error so the user can retry', () => {
    const failed = run([{ type: 'select', level: 'BUSY' }, { type: 'submit' }, { type: 'error', message: 'Network down' }]);
    expect(failed.phase).toBe('error');
    expect(failed.error).toBe('Network down');
    expect(failed.level).toBe('BUSY');
    expect(reportReducer(failed, { type: 'submit' }).phase).toBe('submitting');
  });

  it('rejects unknown levels', () => {
    expect(run([{ type: 'select', level: 'CROWDED' }]).level).toBeNull();
  });

  it('resets for the next report', () => {
    const done = run([{ type: 'select', level: 'LOW' }, { type: 'submit' }, { type: 'success', report: savedReport }]);
    expect(reportReducer(done, { type: 'reset' })).toEqual(initialReportState);
  });
});

describe('withObservedReport', () => {
  it('uses the saved report as the observed state', () => {
    const forecast = { observed: null, forecast: [{ predictedLevel: 'LOW', confidence: 'HIGH' }] };
    const updated = withObservedReport(forecast, savedReport, NOW);
    expect(updated.observed).toEqual({ occupancyLevel: 'BUSY', reportedAt: savedReport.createdAt, minutesAgo: 0 });
    // The prediction itself is left untouched
    expect(updated.forecast).toBe(forecast.forecast);
  });

  it('computes minutesAgo from the server time', () => {
    const updated = withObservedReport(null, savedReport, NOW + 5 * 60000);
    expect(updated.observed.minutesAgo).toBe(5);
  });
});

describe('applyReport', () => {
  const places = [
    { id: 1, name: 'Pharmacie', forecast: { observed: null, forecast: [{ predictedLevel: 'LOW', confidence: 'HIGH' }] }, status: { kind: 'predicted', level: 'LOW', confidence: 'HIGH' } },
    { id: 2, name: 'Poste', forecast: null, status: { kind: 'none' } },
  ];

  it('turns the reported place into an observed status (the pin changes color)', () => {
    const updated = applyReport(places, 1, savedReport, NOW);
    expect(updated[0].status).toEqual({ kind: 'observed', level: 'BUSY', minutesAgo: 0 });
  });

  it('leaves the other places unchanged', () => {
    const updated = applyReport(places, 1, savedReport, NOW);
    expect(updated[1]).toBe(places[1]);
  });

  it('works for a place that had no forecast yet', () => {
    const updated = applyReport(places, 2, { ...savedReport, placeId: 2, occupancyLevel: 'EMPTY' }, NOW);
    expect(updated[1].status).toEqual({ kind: 'observed', level: 'EMPTY', minutesAgo: 0 });
  });
});
