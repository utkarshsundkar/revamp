import React, { useMemo } from 'react';
import { getWorkoutResults } from '../data/storage';
import { exerciseNameToDisplay } from '../pose/poseClassifierProcessor';
import { UserProfile } from '../types';
import { getCurrentMonthNameIST } from '../utils/ios';
import { isDurationExercise } from '../utils/xpManager';

interface ProgressViewProps {
  user: UserProfile;
}

function toDateKey(d: Date): string {
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(
    d.getDate()
  ).padStart(2, '0')}`;
}

export const ProgressView: React.FC<ProgressViewProps> = ({ user }) => {
  const results = useMemo(() => getWorkoutResults(user.id), [user.id]);
  const monthLabel = useMemo(() => getCurrentMonthNameIST(), []);

  const stats = useMemo(() => {
    const totalCalories = Math.round(results.reduce((s, r) => s + r.calorie, 0));
    const totalWorkouts = results.length;

    const todayKey = toDateKey(new Date());
    const todayActiveMin = results
      .filter((r) => toDateKey(new Date(r.timestamp)) === todayKey)
      .reduce((s, r) => s + r.workoutTimeInMin, 0);

    const hours = Math.floor(todayActiveMin / 60);
    const mins = Math.round(todayActiveMin % 60);
    const activeTimeText = hours > 0 ? `${hours}h ${mins}m` : `${mins}m`;

    // Streak
    const activeDates = new Set(results.map((r) => toDateKey(new Date(r.timestamp))));
    let streak = 0;
    const cursor = new Date();
    if (!activeDates.has(toDateKey(cursor))) {
      cursor.setDate(cursor.getDate() - 1);
    }
    while (activeDates.has(toDateKey(cursor))) {
      streak++;
      cursor.setDate(cursor.getDate() - 1);
    }

    // Weekly volume (Mon..Sun of current week)
    const now = new Date();
    const dayIdx = (now.getDay() + 6) % 7; // Mon=0..Sun=6
    const weekStart = new Date(now);
    weekStart.setDate(now.getDate() - dayIdx);
    weekStart.setHours(0, 0, 0, 0);
    const weekEnd = new Date(weekStart);
    weekEnd.setDate(weekStart.getDate() + 7);

    const dailyMinutes = [0, 0, 0, 0, 0, 0, 0];
    for (const r of results) {
      if (r.timestamp >= weekStart.getTime() && r.timestamp < weekEnd.getTime()) {
        const idx = (new Date(r.timestamp).getDay() + 6) % 7;
        dailyMinutes[idx] += r.workoutTimeInMin;
      }
    }
    const maxWeekMin = Math.max(1, ...dailyMinutes);

    // Monthly calendar
    const year = now.getFullYear();
    const month = now.getMonth();
    const todayDay = now.getDate();
    const firstDayOffset = new Date(year, month, 1).getDay(); // 0=Sun..6=Sat
    const daysInMonth = new Date(year, month + 1, 0).getDate();
    const activeMonthDays = new Set<number>();
    for (const r of results) {
      const d = new Date(r.timestamp);
      if (d.getFullYear() === year && d.getMonth() === month) {
        activeMonthDays.add(d.getDate());
      }
    }

    // Personal records per exercise
    const recordMap = new Map<string, number>();
    for (const r of results) {
      const disp = exerciseNameToDisplay(r.exerciseName);
      const val = isDurationExercise(r.exerciseName)
        ? Math.max(1, Math.round(r.workoutTimeInMin * 60))
        : r.repeatedCount;
      const prev = recordMap.get(disp) ?? 0;
      if (val > prev) recordMap.set(disp, val);
    }

    return {
      totalCalories,
      totalWorkouts,
      activeTimeText,
      streak,
      dailyMinutes,
      maxWeekMin,
      firstDayOffset,
      daysInMonth,
      todayDay,
      activeMonthDays,
      records: Array.from(recordMap.entries()),
    };
  }, [results]);

  const weekLabels = ['MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT', 'SUN'];

  return (
    <div className="page-scroll">
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-end', marginBottom: 16 }}>
        <div>
          <div style={{ fontSize: 11, fontWeight: 700, color: 'var(--orange)', letterSpacing: '0.08em' }}>
            ANALYTICS
          </div>
          <h1 style={{ fontSize: 26, margin: 0 }}>PROGRESS</h1>
        </div>
        <span className="brutalist-pill">{monthLabel}</span>
      </div>

      {/* 2x2 Summary Grid */}
      <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10, marginBottom: 16 }}>
        <div className="brutalist-card" style={{ padding: 14 }}>
          <div style={{ fontSize: 10, fontWeight: 700, color: 'var(--muted)' }}>TOTAL CALORIES</div>
          <div style={{ fontSize: 24, fontWeight: 700, color: 'var(--orange)', marginTop: 4 }}>
            {stats.totalCalories.toLocaleString()}
          </div>
          <div style={{ fontSize: 11, color: '#555' }}>kcal burned</div>
        </div>
        <div className="brutalist-card" style={{ padding: 14 }}>
          <div style={{ fontSize: 10, fontWeight: 700, color: 'var(--muted)' }}>TODAY ACTIVE</div>
          <div style={{ fontSize: 24, fontWeight: 700, marginTop: 4 }}>{stats.activeTimeText}</div>
          <div style={{ fontSize: 11, color: '#555' }}>duration today</div>
        </div>
        <div className="brutalist-card" style={{ padding: 14 }}>
          <div style={{ fontSize: 10, fontWeight: 700, color: 'var(--muted)' }}>WORKOUTS</div>
          <div style={{ fontSize: 24, fontWeight: 700, marginTop: 4 }}>{stats.totalWorkouts}</div>
          <div style={{ fontSize: 11, color: '#555' }}>sessions logged</div>
        </div>
        <div className="brutalist-card" style={{ padding: 14 }}>
          <div style={{ fontSize: 10, fontWeight: 700, color: 'var(--muted)' }}>CURRENT STREAK</div>
          <div style={{ fontSize: 24, fontWeight: 700, color: 'var(--green)', marginTop: 4 }}>
            {stats.streak}d
          </div>
          <div style={{ fontSize: 11, color: '#555' }}>consecutive days</div>
        </div>
      </div>

      {/* Weekly Volume Bar Chart */}
      <div className="brutalist-card" style={{ padding: 16, marginBottom: 16 }}>
        <div style={{ fontSize: 12, fontWeight: 700, marginBottom: 12 }}>WEEKLY VOLUME (MINS)</div>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(7, 1fr)', gap: 6, alignItems: 'end', height: 110 }}>
          {stats.dailyMinutes.map((mins, idx) => {
            const m = Math.round(mins);
            const hPct = Math.round((mins / stats.maxWeekMin) * 100);
            return (
              <div
                key={weekLabels[idx]}
                style={{
                  display: 'flex',
                  flexDirection: 'column',
                  alignItems: 'center',
                  height: '100%',
                  justifyContent: 'flex-end',
                }}
              >
                <span style={{ fontSize: 10, color: '#555', marginBottom: 4 }}>{m}m</span>
                <div
                  style={{
                    width: '100%',
                    height: 68,
                    background: '#F4EFE6',
                    border: '1.5px solid #111',
                    display: 'flex',
                    alignItems: 'flex-end',
                  }}
                >
                  <div
                    style={{
                      width: '100%',
                      height: m > 0 ? `${Math.max(12, hPct)}%` : '0%',
                      background: 'var(--orange)',
                    }}
                  />
                </div>
                <span style={{ fontSize: 10, fontWeight: 700, marginTop: 4 }}>{weekLabels[idx]}</span>
              </div>
            );
          })}
        </div>
      </div>

      {/* Monthly Consistency Calendar */}
      <div className="brutalist-card" style={{ padding: 16, marginBottom: 16 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
          <span style={{ fontSize: 12, fontWeight: 700 }}>CONSISTENCY</span>
          <span className="brutalist-pill brutalist-pill-green">
            {stats.activeMonthDays.size} DAYS ACTIVE
          </span>
        </div>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(7, 1fr)', gap: 4, textAlign: 'center', fontSize: 10, fontWeight: 700, color: '#666', marginBottom: 6 }}>
          {['S', 'M', 'T', 'W', 'T', 'F', 'S'].map((d, i) => (
            <div key={i}>{d}</div>
          ))}
        </div>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(7, 1fr)', gap: 4 }}>
          {Array.from({ length: stats.firstDayOffset }).map((_, i) => (
            <div key={`empty-${i}`} />
          ))}
          {Array.from({ length: stats.daysInMonth }, (_, i) => i + 1).map((day) => {
            const active = stats.activeMonthDays.has(day);
            const isToday = day === stats.todayDay;
            return (
              <div
                key={day}
                style={{
                  aspectRatio: '1',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  fontSize: 11,
                  fontWeight: 700,
                  border: isToday ? '2px solid #111' : '1px solid #ccc',
                  background: active ? 'var(--orange)' : '#F4EFE6',
                  color: active ? '#fff' : '#111',
                }}
              >
                {day}
              </div>
            );
          })}
        </div>
      </div>

      {/* Personal Records */}
      <div className="brutalist-card" style={{ padding: 16 }}>
        <div style={{ fontSize: 12, fontWeight: 700, marginBottom: 10 }}>PERSONAL RECORDS</div>
        {stats.records.length === 0 ? (
          <div style={{ fontSize: 13, color: 'var(--muted)' }}>
            Complete workouts to set personal bests!
          </div>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
            {stats.records.map(([name, best]) => (
              <div
                key={name}
                className="brutalist-box"
                style={{
                  padding: '9px 12px',
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                }}
              >
                <span style={{ fontSize: 13, fontWeight: 700 }}>{name}</span>
                <span className="brutalist-pill brutalist-pill-orange">
                  {best} {isDurationExercise(name) ? 'SEC' : 'REPS'}
                </span>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};

