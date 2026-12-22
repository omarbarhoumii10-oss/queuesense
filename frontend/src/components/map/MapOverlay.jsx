import { LocateFixed, Search, X } from 'lucide-react';
import { LEVEL_ORDER, LEVELS, NO_DATA_COLOR } from '../../lib/occupancy.js';
import { PLACE_TYPES } from '../../lib/placeTypes.js';
import './MapOverlay.css';

export function SearchBox({ value, onChange }) {
  return (
    <label className="search-box">
      <Search size={18} className="search-box__icon" aria-hidden="true" />
      <input
        type="search"
        placeholder="Search for a place..."
        value={value}
        onChange={(e) => onChange(e.target.value)}
        aria-label="Search for a place"
      />
      {value && (
        <button type="button" className="search-box__clear" onClick={() => onChange('')} aria-label="Clear search">
          <X size={16} />
        </button>
      )}
    </label>
  );
}

export function TypeFilter({ value, onChange }) {
  const options = [['', 'All'], ...Object.entries(PLACE_TYPES).map(([key, t]) => [key, t.short || t.label])];
  return (
    <div className="type-filter" role="group" aria-label="Filter by type">
      {options.map(([key, label]) => (
        <button
          key={key || 'all'}
          type="button"
          className={`chip${value === key ? ' chip--active' : ''}`}
          aria-pressed={value === key}
          onClick={() => onChange(key)}
        >
          {label}
        </button>
      ))}
    </div>
  );
}

export function FitButton({ onClick }) {
  return (
    <button type="button" className="map-round-button" onClick={onClick} aria-label="Show all places" title="Show all places">
      <LocateFixed size={18} />
    </button>
  );
}

function MiniPin({ hollow }) {
  return (
    <svg width="11" height="15" viewBox="0 0 30 41" aria-hidden="true">
      <path
        d="M15 2C7.8 2 2 7.6 2 14.6 2 23.6 12.6 36 14 37.6a1.4 1.4 0 0 0 2 0C17.4 36 28 23.6 28 14.6 28 7.6 22.2 2 15 2Z"
        fill={hollow ? '#fff' : '#475569'}
        stroke="#475569"
        strokeWidth="4"
      />
    </svg>
  );
}

export function Legend() {
  return (
    <div className="legend" aria-label="Map legend">
      <div className="legend__row">
        {LEVEL_ORDER.map((level) => (
          <span key={level} className="legend__item">
            <span className="legend__dot" style={{ background: LEVELS[level].color }} />
            {LEVELS[level].label}
          </span>
        ))}
      </div>
      <div className="legend__row legend__row--meta">
        <span className="legend__item">
          <MiniPin /> Reported
        </span>
        <span className="legend__item">
          <MiniPin hollow /> Predicted
        </span>
        <span className="legend__item">
          <span className="legend__dot" style={{ background: NO_DATA_COLOR }} />
          No data
        </span>
      </div>
    </div>
  );
}
