import { useEffect, useReducer, useRef } from 'react';
import { createPortal } from 'react-dom';
import { CheckCircle2, Loader2, User, Users, UsersRound, X } from 'lucide-react';
import { postReport } from '../../api/client.js';
import { LEVEL_ORDER, LEVELS } from '../../lib/occupancy.js';
import { initialReportState, reportReducer } from '../../lib/report.js';
import './ReportModal.css';

const LEVEL_ICONS = { EMPTY: User, LOW: Users, MODERATE: Users, BUSY: UsersRound, PACKED: UsersRound };

/**
 * "Report Occupancy" dialog. Sends a real POST /api/places/{id}/reports and hands the
 * saved report (as returned by the server) to onReported.
 */
export default function ReportModal({ place, onClose, onReported }) {
  const [state, dispatch] = useReducer(reportReducer, initialReportState);
  const dialogRef = useRef(null);
  const closeTimer = useRef(null);
  // The parent re-renders after a report (the map updates): keep the latest onClose
  // in a ref so the effect below runs once and the auto-close timer is not cancelled.
  const onCloseRef = useRef(onClose);
  onCloseRef.current = onClose;

  // Focus the dialog, close with Escape, and restore focus when it closes
  useEffect(() => {
    const previous = document.activeElement;
    dialogRef.current?.querySelector('button.level')?.focus();
    const onKey = (e) => {
      if (e.key === 'Escape') {
        e.stopPropagation();
        onCloseRef.current();
      }
    };
    window.addEventListener('keydown', onKey, true);
    return () => {
      window.removeEventListener('keydown', onKey, true);
      clearTimeout(closeTimer.current);
      previous?.focus?.();
    };
  }, []);

  const submit = async () => {
    if (!state.level || state.phase === 'submitting') return;
    dispatch({ type: 'submit' });
    try {
      const report = await postReport(place.id, state.level);
      dispatch({ type: 'success', report });
      onReported(report);
      closeTimer.current = setTimeout(() => onCloseRef.current(), 2200);
    } catch (error) {
      dispatch({ type: 'error', message: error.message });
    }
  };

  const busy = state.phase === 'submitting';

  return createPortal(
    <div className="modal-backdrop" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div className="report-modal" role="dialog" aria-modal="true" aria-labelledby="report-title" ref={dialogRef}>
        <button type="button" className="report-modal__close" onClick={onClose} aria-label="Close">
          <X size={18} />
        </button>

        {state.phase === 'success' ? (
          <div className="report-modal__done" role="status">
            <CheckCircle2 size={48} color={LEVELS[state.report.occupancyLevel].color} />
            <h2 id="report-title">Thanks for reporting!</h2>
            <p>
              <strong>{place.name}</strong> is now shown as{' '}
              <strong style={{ color: LEVELS[state.report.occupancyLevel].color }}>
                {LEVELS[state.report.occupancyLevel].crowd.toLowerCase()}
              </strong>{' '}
              for everyone.
            </p>
            <button type="button" className="report-modal__submit" onClick={onClose}>
              Done
            </button>
          </div>
        ) : (
          <>
            <span className="report-modal__badge">
              <Users size={22} />
            </span>
            <h2 id="report-title">Report Occupancy</h2>
            <p className="report-modal__question">How is the queue right now at {place.name}?</p>

            <div className="levels" role="radiogroup" aria-label="Occupancy level">
              {LEVEL_ORDER.map((level) => {
                const Icon = LEVEL_ICONS[level];
                const selected = state.level === level;
                return (
                  <button
                    key={level}
                    type="button"
                    role="radio"
                    aria-checked={selected}
                    className={`level${selected ? ' level--selected' : ''}`}
                    style={{ '--level-color': LEVELS[level].color, '--level-tint': LEVELS[level].tint }}
                    onClick={() => dispatch({ type: 'select', level })}
                    disabled={busy}
                  >
                    <Icon size={24} color={LEVELS[level].color} strokeWidth={2.2} />
                    <span>{LEVELS[level].label}</span>
                  </button>
                );
              })}
            </div>

            {state.phase === 'error' && (
              <p className="report-modal__error" role="alert">
                Your report was not sent: {state.error}
              </p>
            )}

            <button
              type="button"
              className="report-modal__submit"
              onClick={submit}
              disabled={!state.level || busy}
            >
              {busy ? (
                <>
                  <Loader2 size={18} className="spin" /> Sending...
                </>
              ) : state.phase === 'error' ? (
                'Try again'
              ) : (
                'Submit Report'
              )}
            </button>
            <p className="report-modal__hint">Your report is shown on the map right away, with its time.</p>
          </>
        )}
      </div>
    </div>,
    document.body,
  );
}
