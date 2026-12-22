import L from 'leaflet';
import { LEVELS, NO_DATA_COLOR, SELECTED_COLOR } from '../../lib/occupancy.js';

const PIN_PATH =
  'M15 1C7.3 1 1 7 1 14.6 1 24.2 12.4 37.4 13.9 39.1a1.5 1.5 0 0 0 2.2 0C17.6 37.4 29 24.2 29 14.6 29 7 22.7 1 15 1Z';

/**
 * Teardrop pin, as in the design reference.
 *  - observed (recent real report): solid color
 *  - predicted (estimate only):     white pin with a colored ring, so it never looks like a live value
 *  - none:                          grey
 *  - selected:                      blue and larger
 */
export function pinIcon(status, selected) {
  const color = status.level ? LEVELS[status.level].color : NO_DATA_COLOR;
  const scale = selected ? 1.3 : 1;
  const width = Math.round(30 * scale);
  const height = Math.round(41 * scale);

  let body;
  if (selected) {
    body = `<path d="${PIN_PATH}" fill="${SELECTED_COLOR}" stroke="#fff" stroke-width="2"/>
            <circle cx="15" cy="14.5" r="5.5" fill="#fff"/>`;
  } else if (status.kind === 'predicted') {
    body = `<path d="${PIN_PATH}" fill="#fff" stroke="${color}" stroke-width="3"/>
            <circle cx="15" cy="14.5" r="5" fill="${color}"/>`;
  } else {
    body = `<path d="${PIN_PATH}" fill="${color}" stroke="#fff" stroke-width="2"/>
            <circle cx="15" cy="14.5" r="5" fill="#fff"/>`;
  }

  return L.divIcon({
    className: 'qs-pin',
    html: `<svg width="${width}" height="${height}" viewBox="0 0 30 41" aria-hidden="true">${body}</svg>`,
    iconSize: [width, height],
    iconAnchor: [width / 2, height],
    tooltipAnchor: [0, -height],
  });
}
