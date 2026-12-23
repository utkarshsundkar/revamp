import React, { useState } from 'react';
import {
  CardsIcon,
  HomeIcon,
  ProfileIcon,
  ProgressIcon,
  ShareIosIcon,
} from './components/Icons';
import { getStoredUser, saveStoredUser } from './data/storage';
import { ScreenRoute, TabId, UserProfile } from './types';
import { isIosDevice, isStandalonePwa } from './utils/ios';
import { CardDetailView } from './views/CardDetailView';
import { CardsView } from './views/CardsView';
import { HomeView } from './views/HomeView';
import { PlanBuilderView } from './views/PlanBuilderView';
import { ProfileView } from './views/ProfileView';
import { ProgressView } from './views/ProgressView';
import { WorkoutView } from './views/WorkoutView';
import { WorkoutCancelledView, WorkoutCompletedView } from './views/WorkoutResultView';

const DEFAULT_LOCAL_USER: UserProfile = {
  id: 'local_athlete',
  username: 'ATHLETE',
  email: 'local@arthlete.app',
  isGuest: true,
  onboardingCompleted: true,
};

function getOrCreateLocalUser(): UserProfile {
  const existing = getStoredUser();
  if (existing) return existing;
  saveStoredUser(DEFAULT_LOCAL_USER);
  return DEFAULT_LOCAL_USER;
}

function getActiveTab(route: ScreenRoute): TabId {
  switch (route.name) {
    case 'cards':
    case 'card-detail':
    case 'plan-builder':
      return 'cards';
    case 'progress':
      return 'progress';
    case 'profile':
      return 'profile';
    default:
      return 'home';
  }
}

export const App: React.FC = () => {
  const [user, setUser] = useState<UserProfile>(() => getOrCreateLocalUser());
  const [route, setRoute] = useState<ScreenRoute>({ name: 'home' });
  const [showIosBanner, setShowIosBanner] = useState<boolean>(() => {
    return (
      isIosDevice() &&
      !isStandalonePwa() &&
      localStorage.getItem('arthlete_ios_banner_dismissed') !== '1'
    );
  });

  if (route.name === 'workout') {
    return (
      <WorkoutView
        user={user}
        exerciseName={route.exerciseName}
        targetReps={route.targetReps}
        planId={route.planId}
        onNavigate={setRoute}
      />
    );
  }

  if (route.name === 'workout-completed') {
    return (
      <WorkoutCompletedView
        summary={route.summary}
        onHome={() => setRoute({ name: 'home' })}
      />
    );
  }

  if (route.name === 'workout-cancelled') {
    return <WorkoutCancelledView onHome={() => setRoute({ name: 'home' })} />;
  }

  const activeTab = getActiveTab(route);

  return (
    <div className="app-shell">
      {showIosBanner && (
        <div
          style={{
            background: '#111',
            color: '#fff',
            padding: '8px 12px',
            fontSize: 11,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            gap: 8,
            paddingTop: 'calc(8px + env(safe-area-inset-top))',
          }}
        >
          <span>
            iPhone App: Tap <ShareIosIcon /> <strong>Share</strong> →{' '}
            <strong>Add to Home Screen</strong>
          </span>
          <button
            type="button"
            onClick={() => {
              localStorage.setItem('arthlete_ios_banner_dismissed', '1');
              setShowIosBanner(false);
            }}
            style={{
              background: 'var(--orange)',
              color: '#fff',
              border: '1px solid #fff',
              padding: '2px 7px',
              fontSize: 11,
              fontWeight: 700,
              cursor: 'pointer',
            }}
          >
            ✕
          </button>
        </div>
      )}

      {route.name === 'home' && <HomeView user={user} onNavigate={setRoute} />}
      {route.name === 'cards' && <CardsView user={user} onNavigate={setRoute} />}
      {route.name === 'card-detail' && (
        <CardDetailView
          user={user}
          exerciseName={route.exerciseName}
          index={route.index}
          onNavigate={setRoute}
        />
      )}
      {route.name === 'plan-builder' && (
        <PlanBuilderView
          user={user}
          initialExercise={route.exerciseName}
          onNavigate={setRoute}
        />
      )}
      {route.name === 'progress' && <ProgressView user={user} />}
      {route.name === 'profile' && (
        <ProfileView
          user={user}
          onUserUpdated={(updated) => {
            saveStoredUser(updated);
            setUser(updated);
          }}
          onLogout={() => {
            localStorage.clear();
            const fresh = getOrCreateLocalUser();
            setUser(fresh);
            setRoute({ name: 'home' });
          }}
        />
      )}

      {/* Brutalist 4-Cell Bottom Navbar */}
      <nav className="brutalist-navbar" aria-label="Primary Navigation">
        <div className="brutalist-navbar-grid">
          <button
            type="button"
            className={`brutalist-nav-item ${activeTab === 'home' ? 'active' : ''}`}
            onClick={() => setRoute({ name: 'home' })}
          >
            <HomeIcon filled={activeTab === 'home'} />
            <span>Home</span>
          </button>
          <button
            type="button"
            className={`brutalist-nav-item ${activeTab === 'progress' ? 'active' : ''}`}
            onClick={() => setRoute({ name: 'progress' })}
          >
            <ProgressIcon filled={activeTab === 'progress'} />
            <span>Progress</span>
          </button>
          <button
            type="button"
            className={`brutalist-nav-item ${activeTab === 'cards' ? 'active' : ''}`}
            onClick={() => setRoute({ name: 'cards' })}
          >
            <CardsIcon filled={activeTab === 'cards'} />
            <span>Cards</span>
          </button>
          <button
            type="button"
            className={`brutalist-nav-item ${activeTab === 'profile' ? 'active' : ''}`}
            onClick={() => setRoute({ name: 'profile' })}
          >
            <ProfileIcon filled={activeTab === 'profile'} />
            <span>Profile</span>
          </button>
        </div>
      </nav>
    </div>
  );
};

export default App;
