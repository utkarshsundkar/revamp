import React, { useState } from 'react';
import { EXERCISES } from '../data/exercises';
import { getExerciseXp } from '../data/storage';
import { ScreenRoute, UserProfile } from '../types';
import { getExerciseLevel } from '../utils/xpManager';

interface CardsViewProps {
  user: UserProfile;
  onNavigate: (route: ScreenRoute) => void;
}

const LEVELS = ['All', 'Beginner', 'Intermediate', 'Advance'] as const;

export const CardsView: React.FC<CardsViewProps> = ({ user, onNavigate }) => {
  const [selectedLevel, setSelectedLevel] = useState<(typeof LEVELS)[number]>('All');

  const filtered =
    selectedLevel === 'All'
      ? EXERCISES
      : EXERCISES.filter((ex) => ex.level === selectedLevel);

  return (
    <div className="page-scroll">
      <div
        style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'flex-end',
          marginBottom: 14,
        }}
      >
        <div>
          <div style={{ fontSize: 11, fontWeight: 700, color: 'var(--orange)', letterSpacing: '0.08em' }}>
            EXERCISE DECK
          </div>
          <h1 style={{ fontSize: 26, margin: 0 }}>CARDS</h1>
        </div>
        <span className="brutalist-pill">
          {filtered.length}/{EXERCISES.length}
        </span>
      </div>

      {/* Filter chips */}
      <div style={{ display: 'flex', gap: 8, overflowX: 'auto', paddingBottom: 12 }}>
        {LEVELS.map((lvl) => (
          <button
            key={lvl}
            type="button"
            onClick={() => setSelectedLevel(lvl)}
            className={`brutalist-btn ${
              selectedLevel === lvl ? 'brutalist-btn-black' : 'brutalist-btn-white'
            }`}
            style={{ padding: '7px 12px', fontSize: 11, flexShrink: 0 }}
          >
            {lvl}
          </button>
        ))}
      </div>

      {/* 2-Column Collection Grid */}
      <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
        {filtered.map((ex) => {
          const xp = getExerciseXp(ex.name, user.id);
          const lvl = getExerciseLevel(xp);
          return (
            <button
              key={ex.id}
              type="button"
              onClick={() =>
                onNavigate({ name: 'card-detail', exerciseName: ex.name, index: ex.id })
              }
              className="brutalist-card"
              style={{
                padding: 0,
                textAlign: 'left',
                cursor: 'pointer',
                display: 'flex',
                flexDirection: 'column',
                overflow: 'hidden',
              }}
            >
              <div
                style={{
                  background: '#F4EFE6',
                  borderBottom: '2px solid #111',
                  padding: 10,
                  position: 'relative',
                }}
              >
                <span
                  style={{
                    position: 'absolute',
                    top: 6,
                    left: 6,
                    background: '#111',
                    color: '#fff',
                    fontSize: 10,
                    fontWeight: 700,
                    padding: '2px 6px',
                  }}
                >
                  LVL {lvl}
                </span>
                <img
                  src={ex.imageUrl}
                  onError={(e) => {
                    e.currentTarget.src = ex.fallbackImage;
                  }}
                  alt={ex.name}
                  style={{
                    width: '100%',
                    height: 110,
                    objectFit: 'contain',
                    display: 'block',
                  }}
                />
              </div>
              <div style={{ padding: '10px 10px 12px' }}>
                <div style={{ fontSize: 14, fontWeight: 700 }}>{ex.name}</div>
                <div style={{ fontSize: 11, color: 'var(--muted)', marginTop: 3 }}>
                  {ex.level} • {ex.isDuration ? 'Hold' : 'Reps'}
                </div>
              </div>
            </button>
          );
        })}
      </div>
    </div>
  );
};

