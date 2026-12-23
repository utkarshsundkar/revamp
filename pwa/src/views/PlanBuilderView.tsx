import React, { useState } from 'react';
import { EXERCISES, findExerciseByName } from '../data/exercises';
import { addPlan } from '../data/storage';
import { ScreenRoute, UserProfile } from '../types';
import { getTodayDayNameIST } from '../utils/ios';
import { isDurationExercise } from '../utils/xpManager';

interface PlanBuilderViewProps {
  user: UserProfile;
  initialExercise?: string;
  onNavigate: (route: ScreenRoute) => void;
}

const DAYS = [
  'Monday',
  'Tuesday',
  'Wednesday',
  'Thursday',
  'Friday',
  'Saturday',
  'Sunday',
];

export const PlanBuilderView: React.FC<PlanBuilderViewProps> = ({
  user,
  initialExercise,
  onNavigate,
}) => {
  const [exerciseName, setExerciseName] = useState(initialExercise || EXERCISES[2].name);
  const isDur = isDurationExercise(exerciseName);
  const [repeatCount, setRepeatCount] = useState(isDur ? '30' : '15');
  const [selectedDays, setSelectedDays] = useState<string[]>([getTodayDayNameIST()]);
  const [error, setError] = useState<string | null>(null);

  const toggleDay = (day: string) => {
    setSelectedDays((prev) =>
      prev.includes(day) ? prev.filter((d) => d !== day) : [...prev, day]
    );
  };

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    const count = Number(repeatCount);
    if (!count || count < 1 || count > 300) {
      setError('Enter a target between 1 and 300');
      return;
    }
    if (selectedDays.length === 0) {
      setError('Select at least one day of the week');
      return;
    }
    const ex = findExerciseByName(exerciseName);
    addPlan(
      {
        exercise: ex.name,
        calories: ex.calorie,
        repeatCount: count,
        selectedDays,
        completed: false,
        timeCompleted: null,
      },
      user.id
    );
    onNavigate({ name: 'home' });
  };

  return (
    <div className="page-scroll">
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
        <button
          type="button"
          onClick={() => onNavigate({ name: 'home' })}
          className="brutalist-btn brutalist-btn-white"
          style={{ padding: '7px 12px', fontSize: 12 }}
        >
          ← BACK
        </button>
        <span className="brutalist-pill brutalist-pill-orange">NEW PLAN</span>
      </div>

      <h1 style={{ fontSize: 24, margin: '0 0 14px' }}>SCHEDULE WORKOUT</h1>

      <form onSubmit={handleSave} className="brutalist-card">
        <div className="brutalist-card-accent" />
        <div style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 14 }}>
          {error && (
            <div style={{ border: '2px solid #111', background: '#fee2e2', padding: 10, fontSize: 12, fontWeight: 700 }}>
              {error}
            </div>
          )}

          <div>
            <label style={{ fontSize: 11, fontWeight: 700, display: 'block', marginBottom: 4 }}>
              EXERCISE
            </label>
            <select
              className="brutalist-input"
              value={exerciseName}
              onChange={(e) => setExerciseName(e.target.value)}
            >
              {EXERCISES.map((ex) => (
                <option key={ex.id} value={ex.name}>
                  {ex.name} ({ex.level})
                </option>
              ))}
            </select>
          </div>

          <div>
            <label style={{ fontSize: 11, fontWeight: 700, display: 'block', marginBottom: 4 }}>
              TARGET {isDur ? 'SECONDS' : 'REPETITIONS'} (1–300)
            </label>
            <input
              className="brutalist-input"
              type="number"
              inputMode="numeric"
              min={1}
              max={300}
              value={repeatCount}
              onChange={(e) => setRepeatCount(e.target.value)}
            />
          </div>

          <div>
            <label style={{ fontSize: 11, fontWeight: 700, display: 'block', marginBottom: 8 }}>
              DAYS OF THE WEEK
            </label>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
              {DAYS.map((day) => {
                const active = selectedDays.includes(day);
                return (
                  <button
                    key={day}
                    type="button"
                    onClick={() => toggleDay(day)}
                    className={`brutalist-btn ${
                      active ? 'brutalist-btn-black' : 'brutalist-btn-white'
                    }`}
                    style={{ padding: '9px 10px', fontSize: 12 }}
                  >
                    {active ? '✓ ' : ''}
                    {day}
                  </button>
                );
              })}
            </div>
          </div>

          <button type="submit" className="brutalist-btn brutalist-btn-orange" style={{ width: '100%' }}>
            SAVE TO PLAN
          </button>
        </div>
      </form>
    </div>
  );
};

