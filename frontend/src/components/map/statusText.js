import { LEVELS, NO_DATA_COLOR, formatAgo } from '../../lib/occupancy.js';

/** Short label + dot color for a place status, used on the map and in lists. */
export function statusText(status) {
  switch (status.kind) {
    case 'observed':
      return {
        label: LEVELS[status.level].crowd,
        detail: `Reported ${formatAgo(status.minutesAgo)}`,
        color: LEVELS[status.level].color,
      };
    case 'predicted':
      return {
        label: `Usually ${LEVELS[status.level].label.toLowerCase()}`,
        detail: 'Predicted, no recent report',
        color: LEVELS[status.level].color,
      };
    default:
      return { label: 'No recent updates', detail: 'Not enough data', color: NO_DATA_COLOR };
  }
}
