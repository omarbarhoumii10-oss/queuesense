// Reporting logic, kept free of React so it can be tested on its own.
import { LEVEL_ORDER, currentStatus } from './occupancy.js';

export function isValidLevel(level) {
  return LEVEL_ORDER.includes(level);
}

/**
 * States of the "Report Occupancy" modal:
 *   choosing -> submitting -> success
 *                         \-> error -> (choose again / retry)
 */
export const initialReportState = { phase: 'choosing', level: null, report: null, error: null };

export function reportReducer(state, action) {
  switch (action.type) {
    case 'select':
      if (state.phase === 'submitting' || state.phase === 'success' || !isValidLevel(action.level)) {
        return state;
      }
      return { ...state, phase: 'choosing', level: action.level, error: null };
    case 'submit':
      if (state.phase !== 'choosing' && state.phase !== 'error') return state;
      if (!isValidLevel(state.level)) return state;
      return { ...state, phase: 'submitting', error: null };
    case 'success':
      return { ...state, phase: 'success', report: action.report };
    case 'error':
      return { ...state, phase: 'error', error: action.message };
    case 'reset':
      return initialReportState;
    default:
      return state;
  }
}

/**
 * Puts a report the server just saved into a forecast, as the observed state.
 * Uses the server's own values (level, createdAt): nothing is guessed.
 */
export function withObservedReport(forecast, report, now = Date.now()) {
  const minutesAgo = Math.max(0, Math.floor((now - Date.parse(report.createdAt)) / 60000));
  const observed = { occupancyLevel: report.occupancyLevel, reportedAt: report.createdAt, minutesAgo };
  return { ...(forecast || { forecast: [] }), observed };
}

/** Returns the places list with one place updated after a successful report. */
export function applyReport(places, placeId, report, now = Date.now()) {
  return places.map((place) => {
    if (place.id !== placeId) return place;
    const forecast = withObservedReport(place.forecast, report, now);
    return { ...place, forecast, status: currentStatus(forecast) };
  });
}
