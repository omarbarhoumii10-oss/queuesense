import { useEffect, useRef } from 'react';
import { MapContainer, Marker, TileLayer, Tooltip, ZoomControl, useMap } from 'react-leaflet';
import { ChevronRight } from 'lucide-react';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import { pinIcon } from './pinIcon.js';
import { statusText } from './statusText.js';
import './PlacesMap.css';

const TUNIS = [36.806, 10.181];

// Official OpenStreetMap tiles, softened in CSS (.places-map .leaflet-tile-pane) for a light look.
// Fine for development and demos; a production app with real traffic needs its own tile provider.
const TILES = 'https://tile.openstreetmap.org/{z}/{x}/{y}.png';
const ATTRIBUTION = '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors';

/**
 * Fits the map to the places once, when they first arrive.
 * If a place is already selected (opened from a link), FollowSelection centers on it instead.
 */
function FitOnFirstLoad({ places, selectedId }) {
  const map = useMap();
  const done = useRef(false);
  useEffect(() => {
    if (done.current || places.length === 0) return;
    done.current = true;
    if (places.some((p) => p.id === selectedId)) return;
    if (places.length === 1) {
      map.setView([places[0].latitude, places[0].longitude], 15);
    } else {
      map.fitBounds(places.map((p) => [p.latitude, p.longitude]), { padding: [60, 60], maxZoom: 15 });
    }
  }, [map, places, selectedId]);
  return null;
}

/** Brings the selected place into view. */
function FollowSelection({ place }) {
  const map = useMap();
  const id = place?.id;
  useEffect(() => {
    if (!place) return;
    // The detail panel may have just opened and narrowed the map: measure it again first
    map.invalidateSize();
    const zoom = Math.max(map.getZoom(), 14);
    let target = L.latLng(place.latitude, place.longitude);
    const size = map.getSize();
    if (size.x < 860) {
      // Small screens: the detail sheet covers the bottom, so aim higher on the map
      const point = map.project(target, zoom).add([0, size.y * 0.28]);
      target = map.unproject(point, zoom);
    }
    map.flyTo(target, zoom, { duration: 0.4 });
    // Only when the selection changes, not on every data refresh
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [map, id]);
  return null;
}

/** Leaflet does not notice when its container changes size (panel opening, window resize). */
function AutoResize() {
  const map = useMap();
  useEffect(() => {
    const observer = new ResizeObserver(() => map.invalidateSize());
    observer.observe(map.getContainer());
    return () => observer.disconnect();
  }, [map]);
  return null;
}

/** Exposes the Leaflet map to the parent (for the "fit all" button). */
function MapRef({ mapRef }) {
  mapRef.current = useMap();
  return null;
}

export default function PlacesMap({ places, selectedId, onSelect, mapRef }) {
  const selected = places.find((p) => p.id === selectedId) || null;

  return (
    <MapContainer center={TUNIS} zoom={13} zoomControl={false} className="places-map">
      <TileLayer url={TILES} attribution={ATTRIBUTION} maxZoom={19} />
      <ZoomControl position="bottomright" />
      <MapRef mapRef={mapRef} />
      <AutoResize />
      <FitOnFirstLoad places={places} selectedId={selectedId} />
      <FollowSelection place={selected} />

      {places.map((place) => {
        const isSelected = place.id === selectedId;
        const text = statusText(place.status);
        return (
          <Marker
            key={place.id}
            position={[place.latitude, place.longitude]}
            icon={pinIcon(place.status, isSelected)}
            zIndexOffset={isSelected ? 1000 : 0}
            eventHandlers={{ click: () => onSelect(place.id) }}
            keyboard
            title={`${place.name}: ${text.label}`}
          >
            {isSelected && (
              <Tooltip permanent direction="top" offset={[0, -4]} className="pin-card" interactive={false}>
                <span className="pin-card__dot" style={{ background: text.color }} />
                <span className="pin-card__text">
                  <strong>{place.name}</strong>
                  <span>{text.label}</span>
                </span>
                <ChevronRight size={16} className="pin-card__chevron" />
              </Tooltip>
            )}
          </Marker>
        );
      })}
    </MapContainer>
  );
}
