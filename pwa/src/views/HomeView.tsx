import React, { useMemo, useState } from 'react';
import { PlayIcon } from '../components/Icons';
import { EXERCISES } from '../data/exercises';
import {
  deletePlan,
  getPlansByDay,
  getWorkoutResults,
  updatePlanCompletion,
} from '../data/storage';
import { exerciseNameToDisplay } from '../pose/poseClassifierProcessor';
import { ScreenRoute, UserProfile } from '../types';
import { getTodayDayNameIST } from '../utils/ios';
import { isDurationExercise } from '../utils/xpManager';

interface HomeViewProps {
  user: UserProfile;
  onNavigate: (route: ScreenRoute) => void;
}

const TARGET_MUSCLES = [
  { label: 'CHEST', sub: 'Push up', exerciseName: 'Push up', color: '#FFE8E0' },
  { label: 'LEGS', sub: 'Squat', exerciseName: 'Squat', color: '#E0F2FE' },
  { label: 'CORE', sub: 'Crunches', exerciseName: 'Crunches', color: '#FEF3C7' },
  { label: 'CARDIO', sub: 'Jumping Jacks', exerciseName: 'Jumping Jacks', color: '#DCFCE7' },
];

export const HomeView: React.FC<HomeViewProps> = ({ user, onNavigate }) => {
  const [refreshTick, setRefreshTick] = useState(0);
  const todayIST = useMemo(() => getTodayDayNameIST(), []);

  const { todayPlans, pendingPlans, recentResults, progressPct } = useMemo(() => {
    const allToday = getPlansByDay(todayIST, user.id);
    // Reset plans completed on a previous day
    const startOfToday = new Date();
    startOfToday.setHours(0, 0, 0, 0);
    for (const p of allToday) {
      if (p.completed && p.timeCompleted && p.timeCompleted < startOfToday.getTime()) {
        updatePlanCompletion(p.id, false, null);
        p.completed = false;
      }
    }
    const pending = allToday.filter((p) => !p.completed);
    const results = getWorkoutResults(user.id);
    const todayResults = results.filter((r) => r.timestamp >= startOfToday.getTime());

    const plannedReps = allToday.reduce((sum, p) => sum + p.repeatCount, 0);
    const completedReps = todayResults.reduce((sum, r) => sum + r.repeatedCount, 0);
    const pct =
      plannedReps > 0 ? Math.min(100, Math.round((completedReps / plannedReps) * 100)) : 0;

    return {
      todayPlans: allToday,
      pendingPlans: pending,
      recentResults: results.slice(0, 5),
      progressPct: pct,
    };
  }, [user.id, todayIST, refreshTick]);

  const handleStartMainWorkout = () => {
    const first = pendingPlans[0] || todayPlans[0];
    if (first) {
      onNavigate({
        name: 'workout',
        exerciseName: first.exercise,
        targetReps: first.repeatCount,
        planId: first.id,
      });
    } else {
      onNavigate({ name: 'workout', exerciseName: 'Squat', targetReps: 10 });
    }
  };

  return (
    <div className="page-scroll">
      {/* Header */}
      <div style={{ marginBottom: 18 }}>
        <div
          style={{
            fontSize: 28,
            fontWeight: 700,
            letterSpacing: '0.08em',
            lineHeight: 1.05,
          }}
        >
          READY &nbsp; TO
        </div>
        <div
          style={{
            fontSize: 34,
            fontWeight: 700,
            letterSpacing: '0.05em',
            color: 'var(--orange)',
            lineHeight: 1.05,
          }}
        >
          TRAIN?
        </div>
      </div>

      {/* Main Training Card */}
      <div className="brutalist-card" style={{ marginBottom: 20 }}>
        <div className="brutalist-card-accent" />
        <div style={{ padding: 16 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12 }}>
            <div>
              <div style={{ fontSize: 20, fontWeight: 700 }}>{todayIST} Training</div>
              <div style={{ fontSize: 12, color: 'var(--muted)', marginTop: 2 }}>
                {pendingPlans.length > 0
                  ? `${pendingPlans.length} Moves • Custom Plan`
                  : `${EXERCISES.length} AI Exercises • Ready`}
              </div>
            </div>
            <button
              type="button"
              onClick={handleStartMainWorkout}
              aria-label="Play Training"
              className="brutalist-btn brutalist-btn-orange"
              style={{ width: 46, height: 46, padding: 0 }}
            >
              <PlayIcon />
            </button>
          </div>

          {/* 3-Column Stats */}
          <div
            style={{
              display: 'grid',
              gridTemplateColumns: '1fr 1fr 1fr',
              gap: 8,
              marginTop: 14,
            }}
          >
            <div className="brutalist-box" style={{ padding: '10px 8px', textAlign: 'center' }}>
              <div style={{ fontSize: 18, fontWeight: 700 }}>
                {pendingPlans.length > 0 ? pendingPlans.length : EXERCISES.length}
              </div>
              <div style={{ fontSize: 10, color: 'var(--muted)', fontWeight: 700 }}>EXERCISES</div>
            </div>
            <div className="brutalist-box" style={{ padding: '10px 8px', textAlign: 'center' }}>
              <div style={{ fontSize: 18, fontWeight: 700 }}>
                {pendingPlans.length > 0 ? `${pendingPlans.length * 3}m` : '15m'}
              </div>
              <div style={{ fontSize: 10, color: 'var(--muted)', fontWeight: 700 }}>EST. TIME</div>
            </div>
            <div className="brutalist-box" style={{ padding: '10px 8px', textAlign: 'center' }}>
              <div style={{ fontSize: 18, fontWeight: 700, color: 'var(--orange)' }}>
                {progressPct}%
              </div>
              <div style={{ fontSize: 10, color: 'var(--muted)', fontWeight: 700 }}>GOAL</div>
            </div>
          </div>

          {todayPlans.length > 0 && (
            <div style={{ marginTop: 12 }}>
              <div
                style={{
                  height: 10,
                  border: '2px solid #111',
                  background: '#F4EFE6',
                  overflow: 'hidden',
                }}
              >
                <div
                  style={{
                    width: `${progressPct}%`,
                    height: '100%',
                    background: 'var(--orange)',
                    transition: 'width 0.3s ease',
                  }}
                />
              </div>
            </div>
          )}

          <button
            type="button"
            onClick={handleStartMainWorkout}
            className="brutalist-btn brutalist-btn-orange"
            style={{ width: '100%', marginTop: 14 }}
          >
            START WORKOUT
          </button>
        </div>
      </div>

      {/* Target Muscles Quick Launch */}
      <div style={{ marginBottom: 20 }}>
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            marginBottom: 10,
          }}
        >
          <span style={{ fontSize: 13, fontWeight: 700, letterSpacing: '0.06em' }}>
            QUICK TARGETS
          </span>
          <button
            type="button"
            onClick={() => onNavigate({ name: 'cards' })}
            style={{
              background: 'none',
              border: 'none',
              fontSize: 12,
              fontWeight: 700,
              color: 'var(--orange)',
              cursor: 'pointer',
            }}
          >
            ALL 11 CARDS →
          </button>
        </div>
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
          {TARGET_MUSCLES.map((m) => (
            <button
              key={m.label}
              type="button"
              onClick={() =>
                onNavigate({ name: 'workout', exerciseName: m.exerciseName, targetReps: 10 })
              }
              className="brutalist-card"
              style={{
                background: m.color,
                padding: '12px 12px',
                textAlign: 'left',
                cursor: 'pointer',
                boxShadow: 'var(--shadow-sm)',
              }}
            >
              <div style={{ fontSize: 14, fontWeight: 700 }}>{m.label}</div>
              <div style={{ fontSize: 11, color: '#444', marginTop: 2 }}>{m.sub} • AI Cam</div>
            </button>
          ))}
        </div>
      </div>

      {/* Today's Plan */}
      <div style={{ marginBottom: 20 }}>
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            marginBottom: 10,
          }}
        >
          <span style={{ fontSize: 13, fontWeight: 700, letterSpacing: '0.06em' }}>
            TODAY&apos;S PLAN ({pendingPlans.length} LEFT)
          </span>
          <button
            type="button"
            onClick={() => onNavigate({ name: 'plan-builder' })}
            className="brutalist-btn brutalist-btn-black"
            style={{ padding: '6px 10px', fontSize: 11 }}
          >
            + ADD PLAN
          </button>
        </div>

        {pendingPlans.length === 0 ? (
          <div className="brutalist-card" style={{ padding: 16, textAlign: 'center' }}>
            <div style={{ fontSize: 13, color: 'var(--muted)' }}>
              {todayPlans.length > 0
                ? 'All planned exercises completed for today!'
                : 'There is no plan set for today.'}
            </div>
            <button
              type="button"
              onClick={() => onNavigate({ name: 'plan-builder' })}
              className="brutalist-btn brutalist-btn-white"
              style={{ marginTop: 10, fontSize: 12, padding: '8px 14px' }}
            >
              CREATE {todayIST.toUpperCase()} PLAN
            </button>
          </div>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            {pendingPlans.map((plan) => (
              <div
                key={plan.id}
                className="brutalist-card"
                style={{
                  padding: '12px 14px',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  gap: 10,
                  boxShadow: 'var(--shadow-sm)',
                }}
              >
                <div>
                  <div style={{ fontSize: 15, fontWeight: 700 }}>{plan.exercise}</div>
                  <div style={{ fontSize: 12, color: 'var(--muted)' }}>
                    Target: {plan.repeatCount}{' '}
                    {isDurationExercise(plan.exercise) ? 'sec' : 'reps'}
                  </div>
                </div>
                <div style={{ display: 'flex', gap: 8 }}>
                  <button
                    type="button"
                    onClick={() =>
                      onNavigate({
                        name: 'workout',
                        exerciseName: plan.exercise,
                        targetReps: plan.repeatCount,
                        planId: plan.id,
                      })
                    }
                    className="brutalist-btn brutalist-btn-orange"
                    style={{ padding: '7px 12px', fontSize: 11 }}
                  >
                    TRAIN
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      deletePlan(plan.id);
                      setRefreshTick((t) => t + 1);
                    }}
                    className="brutalist-btn brutalist-btn-white"
                    style={{ padding: '7px 10px', fontSize: 11 }}
                    aria-label="Delete plan"
                  >
                    ✕
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Recent Activity */}
      <div>
        <div style={{ fontSize: 13, fontWeight: 700, letterSpacing: '0.06em', marginBottom: 10 }}>
          RECENT ACTIVITY
        </div>
        {recentResults.length === 0 ? (
          <div className="brutalist-card" style={{ padding: 16, textAlign: 'center', fontSize: 13, color: 'var(--muted)' }}>
            No activities yet. Start a workout to log your first reps!
          </div>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
            {recentResults.map((item, idx) => {
              const isDur = isDurationExercise(item.exerciseName);
              const totalSec = Math.max(1, Math.round(item.workoutTimeInMin * 60));
              const metric = isDur ? `${totalSec} sec` : `${item.repeatedCount} reps`;
              const stripeColors = ['#5362F6', '#00B312', '#F25226'];
              return (
                <div
                  key={item.id}
                  className="brutalist-card"
                  style={{
                    padding: '10px 14px',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    boxShadow: 'var(--shadow-sm)',
                    borderLeft: `6px solid ${stripeColors[idx % stripeColors.length]}`,
                  }}
                >
                  <div>
                    <div style={{ fontSize: 14, fontWeight: 700 }}>
                      {exerciseNameToDisplay(item.exerciseName)}
                    </div>
                    <div style={{ fontSize: 11, color: 'var(--muted)' }}>
                      {new Date(item.timestamp).toLocaleDateString()} • {item.calorie} kcal
                    </div>
                  </div>
                  <span className="brutalist-pill">{metric}</span>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
};

