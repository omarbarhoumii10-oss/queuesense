import { useCallback, useEffect, useState } from 'react';
import { getForecast, getPlaces } from '../api/client.js';
import { currentStatus } from '../lib/occupancy.js';

/**
 * Places matching the filters, each with its forecast (observed + predicted) and the
 * status the map may show.
 * One forecast request per place: fine for a few dozen places. A summary endpoint
 * will be needed before showing hundreds of pins.
 */
export function usePlaces({ type, search }, { refreshMs = 60000 } = {}) {
  const [state, setState] = useState({ places: [], loading: true, error: null });
  const [reloadKey, setReloadKey] = useState(0);
  const [refreshKey, setRefreshKey] = useState(0);

  // Refresh quietly every minute: reports from other people appear and "X min ago" stays true
  useEffect(() => {
    if (!refreshMs) return undefined;
    const id = setInterval(() => setRefreshKey((k) => k + 1), refreshMs);
    return () => clearInterval(id);
  }, [refreshMs]);

  useEffect(() => {
    let cancelled = false;
    setState((s) => ({ ...s, loading: true, error: null }));

    (async () => {
      try {
        const places = await getPlaces({ type, search });
        const forecasts = await Promise.allSettled(places.map((p) => getForecast(p.id)));
        const enriched = places.map((place, i) => {
          const forecast = forecasts[i].status === 'fulfilled' ? forecasts[i].value : null;
          return { ...place, forecast, status: currentStatus(forecast) };
        });
        if (!cancelled) setState({ places: enriched, loading: false, error: null });
      } catch (error) {
        // Keep the last known places: a failed refresh should not empty the map
        if (!cancelled) setState((s) => ({ places: s.places, loading: false, error }));
      }
    })();

    return () => {
      cancelled = true;
    };
  }, [type, search, reloadKey, refreshKey]);

  const reload = useCallback(() => setReloadKey((k) => k + 1), []);
  /** Local update, e.g. right after the user reported: no need to wait for the next refresh. */
  const updatePlaces = useCallback((updater) => {
    setState((s) => ({ ...s, places: updater(s.places) }));
  }, []);
  return { ...state, reload, updatePlaces };
}

/** Value that only changes after `delay` ms without updates (for the search box). */
export function useDebounced(value, delay = 250) {
  const [debounced, setDebounced] = useState(value);
  useEffect(() => {
    const id = setTimeout(() => setDebounced(value), delay);
    return () => clearTimeout(id);
  }, [value, delay]);
  return debounced;
}
