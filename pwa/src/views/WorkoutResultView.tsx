import React from 'react';
import { ScreenRoute } from '../types';

interface CompletedProps {
  summary: Extract<ScreenRoute, { name: 'workout-completed' }>['summary'];
  onHome: () => void;
}

export const WorkoutCompletedView: React.FC<CompletedProps> = ({ summary, onHome }) => {
  return (
    <div className="app-shell">
      <div className="page-scroll" style={{ paddingBottom: 32 }}>
        <div className="brutalist-card" style={{ marginBottom: 18 }}>
          <div className="brutalist-card-accent" />
          <div style={{ padding: 20, textAlign: 'center' }}>
            <div
              style={{
                width: 60,
                height: 60,
                margin: '0 auto 12px',
                border: '2.5px solid #111',
                background: '#00B312',
                color: '#fff',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                fontSize: 30,
                fontWeight: 700,
              }}
            >
              ✓
            </div>
            <div style={{ fontSize: 12, fontWeight: 700, color: 'var(--orange)' }}>GOOD JOB!</div>
            <h1 style={{ fontSize: 28, margin: '4px 0 8px' }}>COMPLETED</h1>
            <p style={{ fontSize: 13, color: '#555', margin: 0 }}>
              Your activity is logged. Keep building momentum!
            </p>

            <div
              style={{
                display: 'grid',
                gridTemplateColumns: '1fr 1fr 1fr',
                gap: 8,
                marginTop: 18,
              }}
            >
              <div className="brutalist-box" style={{ padding: 10 }}>
                <div style={{ fontSize: 16, fontWeight: 700 }}>{summary.timer}</div>
                <div style={{ fontSize: 10, color: 'var(--muted)' }}>TIME</div>
              </div>
              <div className="brutalist-box" style={{ padding: 10 }}>
                <div style={{ fontSize: 16, fontWeight: 700 }}>{summary.totalCalories}</div>
                <div style={{ fontSize: 10, color: 'var(--muted)' }}>KCAL</div>
              </div>
              <div className="brutalist-box" style={{ padding: 10 }}>
                <div style={{ fontSize: 16, fontWeight: 700, color: 'var(--orange)' }}>
                  +{summary.totalXp}
                </div>
                <div style={{ fontSize: 10, color: 'var(--muted)' }}>XP</div>
              </div>
            </div>

            <div style={{ marginTop: 18, textAlign: 'left' }}>
              <div style={{ fontSize: 11, fontWeight: 700, color: 'var(--muted)', marginBottom: 8 }}>
                EXERCISES PERFORMED
              </div>
              {summary.items.length === 0 ? (
                <div className="brutalist-box" style={{ padding: 12, fontSize: 13 }}>
                  No repetitions detected before ending workout.
                </div>
              ) : (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                  {summary.items.map((item) => (
                    <div
                      key={item.exerciseName}
                      className="brutalist-box"
                      style={{
                        padding: '10px 12px',
                        display: 'flex',
                        justifyContent: 'space-between',
                        fontWeight: 700,
                        fontSize: 14,
                      }}
                    >
                      <span>{item.displayName}</span>
                      <span>
                        {item.reps} {item.isDuration ? 'sec' : 'reps'}
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </div>

        <button
          type="button"
          onClick={onHome}
          className="brutalist-btn brutalist-btn-orange"
          style={{ width: '100%' }}
        >
          BACK TO HOME
        </button>
      </div>
    </div>
  );
};

export const WorkoutCancelledView: React.FC<{ onHome: () => void }> = ({ onHome }) => {
  return (
    <div className="app-shell">
      <div className="page-scroll" style={{ paddingBottom: 32 }}>
        <div className="brutalist-card" style={{ marginBottom: 18 }}>
          <div className="brutalist-card-accent" />
          <div style={{ padding: 24, textAlign: 'center' }}>
            <div
              style={{
                width: 60,
                height: 60,
                margin: '0 auto 12px',
                border: '2.5px solid #111',
                background: '#d92d20',
                color: '#fff',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                fontSize: 28,
                fontWeight: 700,
              }}
            >
              ✕
            </div>
            <div style={{ fontSize: 12, fontWeight: 700, color: 'var(--orange)' }}>NO WORRIES</div>
            <h1 style={{ fontSize: 26, margin: '4px 0 10px' }}>WORKOUT CANCELLED</h1>
            <p style={{ fontSize: 13, color: '#555', margin: 0, lineHeight: 1.5 }}>
              Keep the motivation alive, and jump back in whenever you&apos;re ready!
            </p>
          </div>
        </div>

        <button
          type="button"
          onClick={onHome}
          className="brutalist-btn brutalist-btn-black"
          style={{ width: '100%' }}
        >
          HOME
        </button>
      </div>
    </div>
  );
};

