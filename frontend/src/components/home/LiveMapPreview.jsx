import { Link, useNavigate } from 'react-router-dom';
import { useEffect } from 'react';
import { MapContainer, Marker, TileLayer, useMap } from 'react-leaflet';
import { ChevronRight, Radio } from 'lucide-react';
import { usePlaces } from '../../hooks/usePlaces.js';
import { pinIcon } from '../map/pinIcon.js';
import { statusText } from '../map/statusText.js';
import { PLACE_TYPES } from '../../lib/placeTypes.js';
import 'leaflet/dist/leaflet.css';
import '../map/PlacesMap.css';

const TUNIS = [36.806, 10.181];
const STATUS_RANK = { observed: 0, predicted: 1, none: 2 };

/** Frames the pins once they are loaded, leaving room at the top for the floating card. */
function FitPins({ places }) {
  const map = useMap();
  const key = places.map((p) => p.id).join(',');
  useEffect(() => {
    if (places.length === 0) return;
    map.fitBounds(
      places.map((p) => [p.latitude, p.longitude]),
      { paddingTopLeft: [40, 150], paddingBottomRight: [40, 40], maxZoom: 15, animate: false },
    );
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [map, key]);
  return null;
}

/**
 * Small, non-interactive map with the real pins: the hero shows live data, not a stock photo.
 * The floating card is a real place, picked with a fresh report first.
 */
export default function LiveMapPreview() {
  const navigate = useNavigate();
  const { places, loading, error } = usePlaces({ type: '', search: '' });
  const featured = [...places].sort((a, b) => STATUS_RANK[a.status.kind] - STATUS_RANK[b.status.kind])[0];
  const text = featured && statusText(featured.status);

  return (
    <div className="live-preview">
      <MapContainer
        center={TUNIS}
        zoom={13}
        className="places-map"
        zoomControl={false}
        dragging={false}
        scrollWheelZoom={false}
        doubleClickZoom={false}
        touchZoom={false}
        keyboard={false}
        attributionControl
      >
        <TileLayer
          url="https://tile.openstreetmap.org/{z}/{x}/{y}.png"
          attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
        />
        <FitPins places={places} />
        {places.map((place) => (
          <Marker
            key={place.id}
            position={[place.latitude, place.longitude]}
            icon={pinIcon(place.status, place.id === featured?.id)}
            eventHandlers={{ click: () => navigate(`/map?place=${place.id}`) }}
          />
        ))}
      </MapContainer>

      <span className="live-preview__badge">
        <Radio size={13} /> {error ? 'Map preview' : 'Live from the API'}
      </span>

      {featured && (
        <Link to={`/map?place=${featured.id}`} className="live-preview__card">
          <span className="live-preview__dot" style={{ background: text.color }} />
          <span>
            <strong>{(PLACE_TYPES[featured.type] || PLACE_TYPES.OTHER).label}</strong>
            <small>
              {featured.name} · {text.label}
            </small>
          </span>
          <ChevronRight size={16} />
        </Link>
      )}

      {!loading && error && (
        <p className="live-preview__note">Start the backend to see live places here.</p>
      )}
    </div>
  );
}
