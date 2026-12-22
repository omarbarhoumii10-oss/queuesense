import { Clock, Info, Megaphone, Sparkles, Users, X } from 'lucide-react';
import { CONFIDENCE_LABELS, LEVELS, RECENT_MINUTES, formatAgo, hourLabel } from '../../lib/occupancy.js';
import { PLACE_TYPES } from '../../lib/placeTypes.js';
import ForecastChart from './ForecastChart.jsx';
import './PlaceDetailPanel.css';

/** The real, observed state. Never filled with a prediction. */
function ObservedCard({ observed }) {
  if (observed && observed.minutesAgo <= RECENT_MINUTES) {
    const level = LEVELS[observed.occupancyLevel];
    return (
      <div className="status-card" style={{ background: level.tint }}>
        <span className="status-card__icon" style={{ background: level.color }}>
          <Users size={20} color="#fff" />
        </span>
        <div className="status-card__text">
          <strong>{level.crowd}</strong>
          <span>Reported {formatAgo(observed.minutesAgo)}</span>
        </div>
        <span className="tag tag--observed">Observed</span>
      </div>
    );
  }
  return (
    <div className="status-card status-card--empty">
      <span className="status-card__icon status-card__icon--muted">
        <Clock size={20} />
      </span>
      <div className="status-card__text">
        <strong>No recent updates</strong>
        <span>
          {observed
            ? `Last report: ${LEVELS[observed.occupancyLevel].label.toLowerCase()}, ${formatAgo(observed.minutesAgo)}`
            : 'Nobody has reported here yet.'}
        </span>
      </div>
    </div>
  );
}

function PanelSkeleton() {
  return (
    <div className="panel__body" aria-busy="true">
      <div className="skeleton" style={{ height: 26, width: '70%' }} />
      <div className="skeleton" style={{ height: 14, width: '45%' }} />
      <div className="skeleton" style={{ height: 72 }} />
      <div className="skeleton" style={{ height: 180 }} />
    </div>
  );
}

export default function PlaceDetailPanel({ place, forecast, onClose, onReport }) {
  const type = PLACE_TYPES[place.type] || PLACE_TYPES.OTHER;
  const TypeIcon = type.icon;
  const thisHour = forecast?.forecast?.[0];
  const hasPrediction = forecast?.forecast?.some((h) => h.predictedLevel);
  const best = forecast?.bestTime;

  return (
    <aside className="panel" aria-label={`Details for ${place.name}`}>
      <div className="panel__header">
        <span className="panel__type-icon">
          <TypeIcon size={30} strokeWidth={1.75} />
        </span>
        <button type="button" className="panel__close" onClick={onClose} aria-label="Close details">
          <X size={20} />
        </button>
      </div>

      {!forecast ? (
        <PanelSkeleton />
      ) : (
        <div className="panel__body">
          <div>
            <h2 className="panel__title">{place.name}</h2>
            <p className="panel__meta">
              {type.label}
              {place.address && <> · {place.address}</>}
            </p>
          </div>

          <ObservedCard observed={forecast.observed} />

          <button type="button" className="report-button" onClick={onReport}>
            <Megaphone size={18} /> Report occupancy
          </button>

          {thisHour?.predictedLevel && (
            <p className="usually">
              <span className="usually__dot" style={{ borderColor: LEVELS[thisHour.predictedLevel].color }} />
              <span>
                Usually <strong>{LEVELS[thisHour.predictedLevel].label.toLowerCase()}</strong> at this hour
              </span>
              <span className="tag">Predicted</span>
            </p>
          )}

          <section className="forecast">
            <div className="forecast__head">
              <h3>Forecast</h3>
              <span>Next {forecast.forecast.length} hours</span>
            </div>

            {hasPrediction ? (
              <ForecastChart hours={forecast.forecast} bestStart={best?.start} />
            ) : (
              <div className="forecast__empty">
                <Info size={18} />
                <span>{forecast.message || 'Not enough data to predict the next hours.'}</span>
              </div>
            )}

            {best && (
              <div className="best-time">
                <span className="best-time__icon">
                  <Sparkles size={18} />
                </span>
                <div>
                  <span className="best-time__label">Best time to go</span>
                  <strong>
                    {hourLabel(best.start)} · {LEVELS[best.predictedLevel].label}
                  </strong>
                </div>
                <span className="tag">{CONFIDENCE_LABELS[best.confidence]}</span>
              </div>
            )}
          </section>

          <footer className="panel__footer">
            <p>
              {forecast.historyReportCount > 0
                ? `Based on ${forecast.historyReportCount} past reports · ${CONFIDENCE_LABELS[forecast.historyConfidence].toLowerCase()} overall`
                : 'No past reports yet'}
            </p>
            <p className="panel__disclaimer">{forecast.disclaimer}</p>
          </footer>
        </div>
      )}
    </aside>
  );
}
