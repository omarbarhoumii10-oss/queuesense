import { useCallback, useEffect, useState } from 'react';
import { getForecast, getPlaces } from '../api/client.js';
import { currentStatus } from '../lib/occupancy.js';

/**
 * Places matching the filters, each with its forecast (observed + predicted) and the
 * status the map may show.
 * One forecast request per place: fine for a few dozen places. A summary endpoint
 * will be needed before showing hundreds of pins.
 */
export function usePlaces({ type, search }) {
  const [state, setState] = useState({ places: [], loading: true, error: null });
  const [reloadKey, setReloadKey] = useState(0);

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
        if (!cancelled) setState({ places: [], loading: false, error });
      }
    })();

    return () => {
      cancelled = true;
    };
  }, [type, search, reloadKey]);

  const reload = useCallback(() => setReloadKey((k) => k + 1), []);
  return { ...state, reload };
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
