import { useEffect, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { AlertCircle, RotateCw } from 'lucide-react';
import { getForecast } from '../api/client.js';
import { useDebounced, usePlaces } from '../hooks/usePlaces.js';
import PlacesMap from '../components/map/PlacesMap.jsx';
import { FitButton, Legend, SearchBox, TypeFilter } from '../components/map/MapOverlay.jsx';
import PlaceDetailPanel from '../components/place/PlaceDetailPanel.jsx';
import ReportModal from '../components/report/ReportModal.jsx';
import { applyReport, withObservedReport } from '../lib/report.js';
import './ExplorePage.css';

/** The most recently generated of two forecasts (the list refreshes every minute). */
function newest(a, b) {
  if (!a) return b;
  if (!b) return a;
  return Date.parse(b.generatedAt) > Date.parse(a.generatedAt) ? b : a;
}

export default function ExplorePage() {
  const [search, setSearch] = useState('');
  const [type, setType] = useState('');
  // The selected place lives in the URL (/map?place=5): links can be shared and the back button works
  const [params, setParams] = useSearchParams();
  const selectedId = params.get('place') ? Number(params.get('place')) : null;
  const setSelectedId = (id) => setParams(id == null ? {} : { place: String(id) });
  const [freshForecast, setFreshForecast] = useState(null);
  const [reportOpen, setReportOpen] = useState(false);
  const mapRef = useRef(null);

  const debouncedSearch = useDebounced(search.trim());
  const { places, loading, error, reload, updatePlaces } = usePlaces({ type, search: debouncedSearch });
  const selected = places.find((p) => p.id === selectedId) || null;

  // Refresh the forecast of the selected place: "X min ago" must be current
  useEffect(() => {
    if (selectedId == null) return undefined;
    let cancelled = false;
    setFreshForecast(null);
    getForecast(selectedId)
      .then((f) => !cancelled && setFreshForecast(f))
      .catch(() => {});
    return () => {
      cancelled = true;
    };
  }, [selectedId]);

  // Close the panel with Escape (the report modal handles Escape itself)
  useEffect(() => {
    if (reportOpen) return undefined;
    const onKey = (e) => e.key === 'Escape' && setParams({});
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [setParams, reportOpen]);

  /** The server saved the report: show it at once on the pin and in the panel, then re-sync. */
  const handleReported = (report) => {
    updatePlaces((list) => applyReport(list, report.placeId, report));
    setFreshForecast((f) => withObservedReport(f, report));
    getForecast(report.placeId)
      .then(setFreshForecast)
      .catch(() => {});
  };

  const fitAll = () => {
    const map = mapRef.current;
    if (!map || places.length === 0) return;
    map.fitBounds(places.map((p) => [p.latitude, p.longitude]), { padding: [60, 60], maxZoom: 15 });
  };

  return (
    <main className="explore">
      <section className="explore__map">
        <PlacesMap places={places} selectedId={selectedId} onSelect={setSelectedId} mapRef={mapRef} />

        <div className="explore__top">
          <div className="explore__search">
            <SearchBox value={search} onChange={setSearch} />
            <TypeFilter value={type} onChange={setType} />
          </div>
          <FitButton onClick={fitAll} />
        </div>

        {error && (
          <div className="explore__notice explore__notice--error" role="alert">
            <AlertCircle size={18} />
            <span>{error.message}</span>
            <button type="button" onClick={reload}>
              <RotateCw size={14} /> Retry
            </button>
          </div>
        )}
        {!error && !loading && places.length === 0 && (
          <div className="explore__notice" role="status">
            No place matches {debouncedSearch ? `"${debouncedSearch}"` : 'this filter'}.
          </div>
        )}

        <div className="explore__legend">
          <Legend />
        </div>
      </section>

      {selected && (
        <PlaceDetailPanel
          key={selected.id}
          place={selected}
          forecast={newest(freshForecast, selected.forecast)}
          onClose={() => setSelectedId(null)}
          onReport={() => setReportOpen(true)}
        />
      )}

      {reportOpen && selected && (
        <ReportModal place={selected} onClose={() => setReportOpen(false)} onReported={handleReported} />
      )}
    </main>
  );
}
