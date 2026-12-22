import { useEffect, useMemo, useState } from 'react';
import { Link, NavLink, useSearchParams } from 'react-router-dom';
import {
  ArrowRight,
  CalendarDays,
  ChevronDown,
  Clock,
  Info,
  LayoutDashboard,
  Lightbulb,
  Map as MapIcon,
  RefreshCw,
  Sparkles,
  Store,
  TrendingUp,
  Users,
} from 'lucide-react';
import { getForecast, getPatterns, getPlaces } from '../api/client.js';
import TrendChart from '../components/dashboard/TrendChart.jsx';
import WeekHeatmap from '../components/dashboard/WeekHeatmap.jsx';
import {
  averageOccupancy,
  busiestDay,
  busiestSlot,
  calmestSlot,
  peakHours,
  peakOfDay,
  weekSeries,
} from '../lib/dashboard.js';
import { CONFIDENCE_LABELS, LEVEL_ORDER, LEVELS, currentStatus, formatAgo, hourLabel } from '../lib/occupancy.js';
import { PLACE_TYPES } from '../lib/placeTypes.js';
import './BusinessDashboardPage.css';

export default function BusinessDashboardPage() {
  const [params, setParams] = useSearchParams();
  const [places, setPlaces] = useState({ list: [], loading: true, error: null });
  const [data, setData] = useState({ pattern: null, forecast: null, loading: false, error: null });
  const [reloadKey, setReloadKey] = useState(0);

  // All places, for the selector
  useEffect(() => {
    let cancelled = false;
    setPlaces((p) => ({ ...p, loading: true, error: null }));
    getPlaces()
      .then((list) => !cancelled && setPlaces({ list, loading: false, error: null }))
      .catch((error) => !cancelled && setPlaces({ list: [], loading: false, error }));
    return () => {
      cancelled = true;
    };
  }, [reloadKey]);

  const placeId = Number(params.get('place')) || places.list[0]?.id || null;
  const place = places.list.find((p) => p.id === placeId) || null;

  // Patterns and forecast of the selected place
  useEffect(() => {
    if (!placeId) return undefined;
    let cancelled = false;
    setData((d) => ({ ...d, loading: true, error: null }));
    Promise.all([getPatterns(placeId), getForecast(placeId)])
      .then(([pattern, forecast]) => !cancelled && setData({ pattern, forecast, loading: false, error: null }))
      .catch((error) => !cancelled && setData({ pattern: null, forecast: null, loading: false, error }));
    return () => {
      cancelled = true;
    };
  }, [placeId, reloadKey]);

  const figures = useMemo(() => {
    const { pattern } = data;
    if (!pattern) return null;
    const day = busiestDay(pattern);
    return {
      average: averageOccupancy(pattern),
      peak: peakHours(pattern),
      day,
      dayPeak: day && peakOfDay(pattern, day.day),
      calmest: calmestSlot(pattern),
      top: busiestSlot(pattern),
      series: weekSeries(pattern, { openHoursOnly: true }),
    };
  }, [data]);

  const error = places.error || data.error;

  return (
    <div className="dashboard">
      <aside className="dash-sidebar">
        <nav>
          <NavLink to={`/business${placeId ? `?place=${placeId}` : ''}`} className="dash-sidebar__link dash-sidebar__link--active">
            <LayoutDashboard size={18} /> Dashboard
          </NavLink>
          <Link to={placeId ? `/map?place=${placeId}` : '/map'} className="dash-sidebar__link">
            <MapIcon size={18} /> View on map
          </Link>
        </nav>
        <div className="dash-sidebar__note">
          <Info size={16} />
          <p>
            Figures come from crowd reports, not cameras or tickets. The occupancy index goes from 0% (empty) to
            100% (packed).
          </p>
        </div>
      </aside>

      <main className="dash-main">
        <header className="dash-header">
          <div>
            <h1>Business Dashboard</h1>
            <p>Track your queue patterns and plan better.</p>
          </div>
          <label className="place-select">
            <Store size={16} />
            <select
              value={placeId ?? ''}
              onChange={(e) => setParams({ place: e.target.value })}
              disabled={places.loading || places.list.length === 0}
              aria-label="Place"
            >
              {places.list.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.name}
                </option>
              ))}
            </select>
            <ChevronDown size={16} className="place-select__chevron" />
          </label>
        </header>

        {error ? (
          <div className="dash-notice" role="alert">
            <p>{error.message}</p>
            <button type="button" onClick={() => setReloadKey((k) => k + 1)}>
              <RefreshCw size={15} /> Retry
            </button>
          </div>
        ) : !places.loading && places.list.length === 0 ? (
          <div className="dash-notice">
            <p>No place yet. Add one with POST /api/places, or start the backend with the simulator.</p>
          </div>
        ) : (
          <Content place={place} data={data} figures={figures} />
        )}
      </main>
    </div>
  );
}

function Content({ place, data, figures }) {
  if (!figures || data.loading) {
    return (
      <div className="dash-grid" aria-busy="true">
        <div className="kpis">
          {[0, 1, 2].map((i) => (
            <div key={i} className="card kpi skeleton" />
          ))}
        </div>
        <div className="card skeleton" style={{ height: 320 }} />
      </div>
    );
  }

  const { pattern, forecast } = data;
  const { average, peak, day, dayPeak, calmest, top, series } = figures;
  const hasHistory = average != null;
  const averageLevel = average && LEVEL_ORDER[Math.round(average.score)];

  return (
    <div className="dash-grid">
      <p className="dash-meta">
        <strong>{place?.name}</strong> · {place && (PLACE_TYPES[place.type] || PLACE_TYPES.OTHER).label} · {pattern.historyReportCount} reports ·{' '}
        <span className={`conf conf--${pattern.historyConfidence.toLowerCase()}`}>
          {CONFIDENCE_LABELS[pattern.historyConfidence]}
        </span>
      </p>

      <div className="kpis">
        <Kpi
          icon={Users}
          label="Avg. occupancy"
          value={average ? `${average.percent}%` : null}
          sub={averageLevel && `${LEVELS[averageLevel].label} on average, open hours`}
        />
        <Kpi icon={TrendingUp} label="Peak hour" value={peak?.label} sub={peak && `Typical day · ${peak.percent}%`} />
        <Kpi icon={CalendarDays} label="Busiest day" value={day?.short} sub={day && `${day.long} · avg ${day.percent}%`} />
      </div>

      <div className="dash-row">
        <section className="card trend">
          <div className="card__head">
            <h2>Occupancy Trend</h2>
            <span className="card__hint">Typical week · newer reports count more</span>
          </div>
          {hasHistory ? (
            <TrendChart series={series} peak={top} />
          ) : (
            <EmptyState text={`Not enough reports yet to draw a typical week. ${pattern.historyReportCount} reports so far.`} />
          )}
        </section>

        <section className="card insights">
          <h2>
            <Lightbulb size={18} color="#F59E0B" /> Insights
          </h2>
          <RightNow forecast={forecast} />
          {hasHistory ? (
            <ul>
              {day && dayPeak && (
                <li>
                  Busiest time is{' '}
                  <strong>
                    {dayPeak.label} on {day.long}s
                  </strong>
                  .
                </li>
              )}
              {calmest && (
                <li>
                  Calmest open hour: <strong>{calmest.label}</strong> (usually {LEVELS[calmest.level].label.toLowerCase()}
                  ).
                </li>
              )}
              {peak && (
                <li>
                  Plan extra staff around <strong>{peak.label}</strong>.
                </li>
              )}
            </ul>
          ) : (
            <p className="insights__empty">Insights appear once the place has enough reports.</p>
          )}
          <Link to={`/map?place=${pattern.placeId}`} className="insights__link">
            View on map <ArrowRight size={15} />
          </Link>
        </section>
      </div>

      {hasHistory && (
        <section className="card">
          <div className="card__head">
            <h2>Typical week</h2>
            <span className="card__hint">Hover a cell for details · times in {pattern.timezone}</span>
          </div>
          <WeekHeatmap pattern={pattern} />
          <div className="heatmap-legend">
            {LEVEL_ORDER.map((level) => (
              <span key={level}>
                <i style={{ background: LEVELS[level].color }} /> {LEVELS[level].label}
              </span>
            ))}
            <span>
              <i className="heatmap-legend__empty" /> No data
            </span>
          </div>
        </section>
      )}
    </div>
  );
}

function Kpi({ icon: Icon, label, value, sub }) {
  return (
    <div className="card kpi">
      <span className="kpi__icon">
        <Icon size={20} />
      </span>
      <div>
        <span className="kpi__label">{label}</span>
        {value ? (
          <>
            <strong className="kpi__value">{value}</strong>
            <span className="kpi__sub">{sub}</span>
          </>
        ) : (
          <>
            <strong className="kpi__value kpi__value--none">—</strong>
            <span className="kpi__sub">Not enough data yet</span>
          </>
        )}
      </div>
    </div>
  );
}

/** What is happening now, with the same observed / predicted rules as the map. */
function RightNow({ forecast }) {
  const status = currentStatus(forecast);
  const best = forecast?.bestTime;
  return (
    <div className="right-now">
      <span className="right-now__title">
        <Clock size={14} /> Right now
      </span>
      {status.kind === 'observed' && (
        <p>
          <strong style={{ color: LEVELS[status.level].color }}>{LEVELS[status.level].crowd}</strong>, reported{' '}
          {formatAgo(status.minutesAgo)} <span className="tag tag--observed">Observed</span>
        </p>
      )}
      {status.kind === 'predicted' && (
        <p>
          No recent updates. Usually <strong>{LEVELS[status.level].label.toLowerCase()}</strong> at this hour{' '}
          <span className="tag">Predicted</span>
        </p>
      )}
      {status.kind === 'none' && <p>No recent updates, and no history for this hour.</p>}
      {best && (
        <p className="right-now__best">
          <Sparkles size={14} /> Calmest in the next hours: {hourLabel(best.start)} ·{' '}
          {LEVELS[best.predictedLevel].label}
        </p>
      )}
    </div>
  );
}

function EmptyState({ text }) {
  return (
    <div className="dash-empty">
      <Info size={18} />
      <p>{text}</p>
    </div>
  );
}
