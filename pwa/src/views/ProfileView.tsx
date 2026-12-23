import React, { useState } from 'react';
import { ShareIosIcon } from '../components/Icons';
import {
  getUserMetrics,
  getUserProfileXp,
  saveUserMetrics,
} from '../data/storage';
import { UserMetrics, UserProfile } from '../types';
import { isIosDevice, isStandalonePwa } from '../utils/ios';
import {
  getProfileLevel,
  getXpRequiredForProfileLevel,
} from '../utils/xpManager';

interface ProfileViewProps {
  user: UserProfile;
  onUserUpdated: (user: UserProfile) => void;
  onLogout: () => void;
}

function getInitials(name: string): string {
  const clean = name.trim();
  if (!clean) return 'AR';
  const parts = clean.split(/\s+/).filter(Boolean);
  if (parts.length >= 2) return (parts[0][0] + parts[1][0]).toUpperCase();
  return clean.slice(0, 2).toUpperCase();
}

export const ProfileView: React.FC<ProfileViewProps> = ({
  user,
  onUserUpdated,
  onLogout,
}) => {
  const [totalXp] = useState(() => getUserProfileXp(user.id));
  const [metrics, setMetrics] = useState<UserMetrics>(() => getUserMetrics(user.id));
  const [editingMetrics, setEditingMetrics] = useState(false);
  const [nameInput, setNameInput] = useState(user.username);
  const [statusMsg, setStatusMsg] = useState<string | null>(null);

  const level = getProfileLevel(totalXp);
  const curThresh = getXpRequiredForProfileLevel(level);
  const nextThresh = getXpRequiredForProfileLevel(level + 1);
  const xpInLevel = Math.max(0, totalXp - curThresh);
  const xpForLevel = Math.max(1, nextThresh - curThresh);
  const fillPct = Math.min(100, Math.round((xpInLevel / xpForLevel) * 100));

  const handleSaveMetrics = (e: React.FormEvent) => {
    e.preventDefault();
    saveUserMetrics(metrics, user.id);
    if (nameInput.trim() && nameInput.trim() !== user.username) {
      onUserUpdated({ ...user, username: nameInput.trim() });
    }
    setEditingMetrics(false);
    setStatusMsg('Profile & body metrics saved locally');
  };

  const showIosGuide = isIosDevice() && !isStandalonePwa();

  return (
    <div className="page-scroll">
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-end', marginBottom: 16 }}>
        <div>
          <div style={{ fontSize: 11, fontWeight: 700, color: 'var(--orange)', letterSpacing: '0.08em' }}>
            LOCAL TEST MODE
          </div>
          <h1 style={{ fontSize: 26, margin: 0 }}>PROFILE</h1>
        </div>
        <span className="brutalist-pill brutalist-pill-orange">LVL {level}</span>
      </div>

      {statusMsg && (
        <div
          className="brutalist-box"
          style={{ padding: '10px 12px', marginBottom: 14, fontSize: 12, fontWeight: 700 }}
        >
          {statusMsg}
        </div>
      )}

      {/* Athlete Card */}
      <div className="brutalist-card" style={{ marginBottom: 16 }}>
        <div className="brutalist-card-accent" />
        <div style={{ padding: 16 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
            <div
              style={{
                width: 60,
                height: 60,
                borderRadius: '50%',
                border: '2.5px solid #111',
                background: 'var(--orange)',
                color: '#fff',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                fontSize: 22,
                fontWeight: 700,
                flexShrink: 0,
              }}
            >
              {getInitials(user.username)}
            </div>
            <div style={{ flex: 1, minWidth: 0 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                <span style={{ fontSize: 19, fontWeight: 700 }}>
                  {user.username.toUpperCase()}
                </span>
                <span className="brutalist-pill brutalist-pill-green">LOCAL</span>
              </div>
              <div style={{ fontSize: 12, color: 'var(--muted)' }}>
                Saved on this device
              </div>
            </div>
          </div>

          {/* XP Progress */}
          <div className="brutalist-box" style={{ padding: 12, marginTop: 14 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 11, fontWeight: 700 }}>
              <span>LEVEL {level} PROGRESS ({totalXp.toLocaleString()} XP)</span>
              <span>
                {xpInLevel.toLocaleString()} / {xpForLevel.toLocaleString()} XP
              </span>
            </div>
            <div
              style={{
                height: 10,
                border: '2px solid #111',
                background: '#fff',
                marginTop: 6,
              }}
            >
              <div style={{ width: `${fillPct}%`, height: '100%', background: 'var(--orange)' }} />
            </div>
          </div>
        </div>
      </div>

      {/* Body Metrics Card */}
      <div className="brutalist-card" style={{ padding: 16, marginBottom: 16 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
          <span style={{ fontSize: 12, fontWeight: 700 }}>BODY METRICS (FOR CALORIES)</span>
          <button
            type="button"
            onClick={() => setEditingMetrics((v) => !v)}
            className="brutalist-btn brutalist-btn-white"
            style={{ padding: '4px 10px', fontSize: 11 }}
          >
            {editingMetrics ? 'CANCEL' : 'EDIT'}
          </button>
        </div>

        {editingMetrics ? (
          <form onSubmit={handleSaveMetrics} style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            <div>
              <label style={{ fontSize: 10, fontWeight: 700 }}>NAME</label>
              <input
                className="brutalist-input"
                type="text"
                value={nameInput}
                onChange={(e) => setNameInput(e.target.value)}
              />
            </div>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr', gap: 8 }}>
              <div>
                <label style={{ fontSize: 10, fontWeight: 700 }}>AGE</label>
                <input
                  className="brutalist-input"
                  type="number"
                  value={metrics.age}
                  onChange={(e) => setMetrics({ ...metrics, age: Number(e.target.value) })}
                />
              </div>
              <div>
                <label style={{ fontSize: 10, fontWeight: 700 }}>HEIGHT (CM)</label>
                <input
                  className="brutalist-input"
                  type="number"
                  value={metrics.heightCm}
                  onChange={(e) => setMetrics({ ...metrics, heightCm: Number(e.target.value) })}
                />
              </div>
              <div>
                <label style={{ fontSize: 10, fontWeight: 700 }}>WEIGHT (KG)</label>
                <input
                  className="brutalist-input"
                  type="number"
                  value={metrics.weightKg}
                  onChange={(e) => setMetrics({ ...metrics, weightKg: Number(e.target.value) })}
                />
              </div>
            </div>
            <button type="submit" className="brutalist-btn brutalist-btn-orange">
              SAVE METRICS
            </button>
          </form>
        ) : (
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr', gap: 8 }}>
            <div className="brutalist-box" style={{ padding: 10, textAlign: 'center' }}>
              <div style={{ fontSize: 17, fontWeight: 700 }}>{metrics.age}</div>
              <div style={{ fontSize: 10, color: 'var(--muted)' }}>AGE</div>
            </div>
            <div className="brutalist-box" style={{ padding: 10, textAlign: 'center' }}>
              <div style={{ fontSize: 17, fontWeight: 700 }}>{metrics.heightCm}cm</div>
              <div style={{ fontSize: 10, color: 'var(--muted)' }}>HEIGHT</div>
            </div>
            <div className="brutalist-box" style={{ padding: 10, textAlign: 'center' }}>
              <div style={{ fontSize: 17, fontWeight: 700 }}>{metrics.weightKg}kg</div>
              <div style={{ fontSize: 10, color: 'var(--muted)' }}>WEIGHT</div>
            </div>
          </div>
        )}
      </div>

      {/* iOS Install Guide */}
      {showIosGuide && (
        <div className="brutalist-card" style={{ padding: 14, marginBottom: 16, background: '#FFF7ED' }}>
          <div style={{ fontSize: 12, fontWeight: 700, color: 'var(--orange)' }}>
            INSTALL AS IPHONE APP (PWA)
          </div>
          <p style={{ fontSize: 12, lineHeight: 1.5, margin: '6px 0 0' }}>
            In Safari, tap the <strong>Share</strong> icon <ShareIosIcon /> at the bottom, then tap{' '}
            <strong>&quot;Add to Home Screen&quot;</strong> for fullscreen workouts without browser bars.
          </p>
        </div>
      )}

      <button
        type="button"
        onClick={() => {
          onLogout();
          setStatusMsg('Local workout data reset');
        }}
        className="brutalist-btn brutalist-btn-black"
        style={{ width: '100%' }}
      >
        RESET LOCAL DATA
      </button>
    </div>
  );
};
