import React, { useEffect, useState } from 'react';
import { EXERCISES, findExerciseByName } from '../data/exercises';
import { addPlan, getExerciseXp } from '../data/storage';
import { ScreenRoute, UserProfile } from '../types';
import { getTodayDayNameIST } from '../utils/ios';
import {
  getExerciseLevel,
  getXpRequiredForExerciseLevel,
} from '../utils/xpManager';

interface CardDetailViewProps {
  user: UserProfile;
  exerciseName: string;
  index: number;
  onNavigate: (route: ScreenRoute) => void;
}

function renderBars(filled: number): string {
  return Array.from({ length: 5 }, (_, i) => (i < filled ? '■' : '□')).join(' ');
}

export const CardDetailView: React.FC<CardDetailViewProps> = ({
  user,
  exerciseName,
  index,
  onNavigate,
}) => {
  const ex = findExerciseByName(exerciseName);
  const [frameIdx, setFrameIdx] = useState(0);
  const [imgSrc, setImgSrc] = useState(ex.slideshowUrls[0] || ex.fallbackImage);

  useEffect(() => {
    setFrameIdx(0);
    setImgSrc(ex.slideshowUrls[0] || ex.fallbackImage);
    if (ex.slideshowUrls.length <= 1) return;
    const id = window.setInterval(() => {
      setFrameIdx((prev) => {
        const next = (prev + 1) % ex.slideshowUrls.length;
        setImgSrc(ex.slideshowUrls[next]);
        return next;
      });
    }, 750);
    return () => window.clearInterval(id);
  }, [ex]);

  const exerciseXp = getExerciseXp(ex.name, user.id);
  const level = getExerciseLevel(exerciseXp);
  const curThresh = getXpRequiredForExerciseLevel(level);
  const nextThresh = getXpRequiredForExerciseLevel(level + 1);
  const xpInLevel = Math.max(0, exerciseXp - curThresh);
  const xpForLevel = Math.max(1, nextThresh - curThresh);
  const pct = Math.min(100, Math.round((xpInLevel / xpForLevel) * 100));

  const handleStartNow = () => {
    const today = getTodayDayNameIST();
    const created = addPlan(
      {
        exercise: ex.name,
        calories: ex.calorie,
        repeatCount: ex.isDuration ? 30 : 10,
        selectedDays: [today],
        completed: false,
        timeCompleted: null,
      },
      user.id
    );
    onNavigate({
      name: 'workout',
      exerciseName: ex.name,
      targetReps: created.repeatCount,
      planId: created.id,
    });
  };

  return (
    <div className="page-scroll">
      <div
        style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          marginBottom: 14,
        }}
      >
        <button
          type="button"
          onClick={() => onNavigate({ name: 'cards' })}
          className="brutalist-btn brutalist-btn-white"
          style={{ padding: '7px 12px', fontSize: 12 }}
        >
          ← ALBUM
        </button>
        <span className="brutalist-pill">
          {String(index || ex.id).padStart(2, '0')} / {String(EXERCISES.length).padStart(2, '0')}
        </span>
      </div>

      {/* Main Card */}
      <div className="brutalist-card" style={{ marginBottom: 16 }}>
        <div className="brutalist-card-accent" />
        <div
          style={{
            background: '#F4EFE6',
            borderBottom: '2px solid #111',
            padding: 18,
            display: 'flex',
            justifyContent: 'center',
          }}
        >
          <img
            src={imgSrc}
            onError={() => setImgSrc(ex.fallbackImage)}
            alt={ex.name}
            style={{ height: 190, objectFit: 'contain' }}
          />
        </div>

        <div style={{ padding: 16 }}>
          <div style={{ fontSize: 24, fontWeight: 700 }}>{ex.name.toUpperCase()}</div>
          <div style={{ fontSize: 11, color: 'var(--orange)', fontWeight: 700, marginTop: 2 }}>
            {ex.subtitle}
          </div>

          {/* XP Level Bar */}
          <div className="brutalist-box" style={{ padding: 10, marginTop: 12 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12, fontWeight: 700 }}>
              <span>LVL {level}</span>
              <span>
                {xpInLevel} / {xpForLevel} XP
              </span>
            </div>
            <div
              style={{
                height: 8,
                border: '2px solid #111',
                background: '#fff',
                marginTop: 6,
              }}
            >
              <div style={{ width: `${pct}%`, height: '100%', background: 'var(--orange)' }} />
            </div>
          </div>

          {/* Attribute Bars */}
          <div style={{ marginTop: 14, display: 'flex', flexDirection: 'column', gap: 6, fontSize: 13 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between' }}>
              <span style={{ fontWeight: 700 }}>STRENGTH</span>
              <span>{renderBars(ex.strengthBars)}</span>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between' }}>
              <span style={{ fontWeight: 700 }}>CONTROL</span>
              <span>{renderBars(ex.controlBars)}</span>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between' }}>
              <span style={{ fontWeight: 700 }}>FOCUS</span>
              <span>{renderBars(ex.focusBars)}</span>
            </div>
          </div>

          {/* Muscle Pills */}
          <div style={{ display: 'flex', gap: 8, marginTop: 14 }}>
            <span className="brutalist-pill brutalist-pill-orange">{ex.muscles[0]}</span>
            <span className="brutalist-pill">{ex.muscles[1]}</span>
            <span className="brutalist-pill">{ex.level}</span>
          </div>

          {/* Next Unlock */}
          <div className="brutalist-box" style={{ padding: 12, marginTop: 14 }}>
            <div style={{ fontSize: 10, color: 'var(--muted)', fontWeight: 700 }}>NEXT UNLOCK</div>
            <div style={{ fontSize: 14, fontWeight: 700, marginTop: 2 }}>{ex.nextUnlockTitle}</div>
            <div style={{ fontSize: 12, color: '#444', marginTop: 2 }}>{ex.nextUnlockDesc}</div>
          </div>

          {/* About */}
          <div style={{ marginTop: 14 }}>
            <div style={{ fontSize: 11, fontWeight: 700, color: 'var(--muted)' }}>HOW TO PERFORM</div>
            <p style={{ fontSize: 13, lineHeight: 1.5, margin: '4px 0 0' }}>{ex.about}</p>
          </div>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: '1fr 1.5fr', gap: 10 }}>
        <button
          type="button"
          onClick={() =>
            onNavigate({
              name: 'plan-builder',
              exerciseName: ex.name,
              caloriesPerRep: ex.calorie,
            })
          }
          className="brutalist-btn brutalist-btn-white"
        >
          + PLAN
        </button>
        <button
          type="button"
          onClick={handleStartNow}
          className="brutalist-btn brutalist-btn-orange"
        >
          START WORKOUT
        </button>
      </div>
    </div>
  );
};

