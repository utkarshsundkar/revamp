import { UserMetrics, UserProfile, WorkoutPlan, WorkoutResultRecord } from '../types';
import { ALL_XP_EXERCISE_KEYS, normalizeExerciseName } from '../utils/xpManager';

const KEYS = {
  ACCESS_TOKEN: 'arthlete_access_token',
  REFRESH_TOKEN: 'arthlete_refresh_token',
  USER_PROFILE: 'arthlete_user_profile',
  PLANS: 'arthlete_workout_plans',
  RESULTS: 'arthlete_workout_results',
};

function uid(userId?: string | null): string {
  return userId && userId.trim() ? userId : getStoredUser()?.id ?? 'guest_user';
}

export function getAccessToken(): string | null {
  return localStorage.getItem(KEYS.ACCESS_TOKEN);
}

export function getRefreshToken(): string | null {
  return localStorage.getItem(KEYS.REFRESH_TOKEN);
}

export function saveTokens(accessToken: string, refreshToken: string): void {
  localStorage.setItem(KEYS.ACCESS_TOKEN, accessToken);
  localStorage.setItem(KEYS.REFRESH_TOKEN, refreshToken);
}

export function getStoredUser(): UserProfile | null {
  const raw = localStorage.getItem(KEYS.USER_PROFILE);
  if (!raw) return null;
  try {
    return JSON.parse(raw) as UserProfile;
  } catch {
    return null;
  }
}

export function saveStoredUser(user: UserProfile): void {
  localStorage.setItem(KEYS.USER_PROFILE, JSON.stringify(user));
}

export function clearAuthStorage(): void {
  localStorage.removeItem(KEYS.ACCESS_TOKEN);
  localStorage.removeItem(KEYS.REFRESH_TOKEN);
  localStorage.removeItem(KEYS.USER_PROFILE);
}

export function isFirstTimeLaunch(userId?: string | null): boolean {
  const val = localStorage.getItem(`isFirstTimeLaunch_${uid(userId)}`);
  return val === null ? true : val === 'true';
}

export function setFirstTimeLaunch(isFirst: boolean, userId?: string | null): void {
  localStorage.setItem(`isFirstTimeLaunch_${uid(userId)}`, String(isFirst));
}

export function getUserMetrics(userId?: string | null): UserMetrics {
  const raw = localStorage.getItem(`user_metrics_${uid(userId)}`);
  if (raw) {
    try {
      return JSON.parse(raw) as UserMetrics;
    } catch {
      // ignore
    }
  }
  return {
    age: 21,
    heightCm: 175,
    weightKg: 70,
    gender: 'Male',
    fitnessLevel: 'beginner',
  };
}

export function saveUserMetrics(metrics: UserMetrics, userId?: string | null): void {
  localStorage.setItem(`user_metrics_${uid(userId)}`, JSON.stringify(metrics));
}

// ----- XP -----

export function getUserProfileXp(userId?: string | null): number {
  const id = uid(userId);
  const direct = Number(localStorage.getItem(`user_profile_xp_${id}`) ?? '0');
  let sumEx = 0;
  for (const key of ALL_XP_EXERCISE_KEYS) {
    sumEx += getExerciseXp(key, id);
  }
  const best = Math.max(direct, sumEx);
  if (best !== direct) {
    localStorage.setItem(`user_profile_xp_${id}`, String(best));
  }
  return best;
}

export function setUserProfileXp(xp: number, userId?: string | null): void {
  localStorage.setItem(`user_profile_xp_${uid(userId)}`, String(Math.max(0, Math.floor(xp))));
}

export function addProfileXp(earnedXp: number, userId?: string | null): number {
  const id = uid(userId);
  const next = getUserProfileXp(id) + earnedXp;
  setUserProfileXp(next, id);
  return next;
}

export function getExerciseXp(exerciseName: string, userId?: string | null): number {
  const id = uid(userId);
  const norm = normalizeExerciseName(exerciseName);
  return Number(localStorage.getItem(`exercise_xp_${id}_${norm}`) ?? '0');
}

export function setExerciseXp(exerciseName: string, xp: number, userId?: string | null): void {
  const id = uid(userId);
  const norm = normalizeExerciseName(exerciseName);
  localStorage.setItem(`exercise_xp_${id}_${norm}`, String(Math.max(0, Math.floor(xp))));
}

export function addExerciseXp(exerciseName: string, earnedXp: number, userId?: string | null): number {
  const id = uid(userId);
  const next = getExerciseXp(exerciseName, id) + earnedXp;
  setExerciseXp(exerciseName, next, id);
  return next;
}

// ----- Plans -----

function getAllPlansRaw(): WorkoutPlan[] {
  const raw = localStorage.getItem(KEYS.PLANS);
  if (!raw) return [];
  try {
    return JSON.parse(raw) as WorkoutPlan[];
  } catch {
    return [];
  }
}

function saveAllPlansRaw(plans: WorkoutPlan[]): void {
  localStorage.setItem(KEYS.PLANS, JSON.stringify(plans));
}

export function getPlansForUser(userId?: string | null): WorkoutPlan[] {
  const id = uid(userId);
  return getAllPlansRaw().filter((p) => p.userId === id);
}

export function getPlansByDay(dayName: string, userId?: string | null): WorkoutPlan[] {
  const id = uid(userId);
  return getAllPlansRaw().filter(
    (p) =>
      p.userId === id &&
      p.selectedDays.some((d) => d.toLowerCase() === dayName.toLowerCase())
  );
}

export function addPlan(plan: Omit<WorkoutPlan, 'id' | 'userId'>, userId?: string | null): WorkoutPlan {
  const id = uid(userId);
  const all = getAllPlansRaw();
  const created: WorkoutPlan = {
    ...plan,
    id: `plan_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`,
    userId: id,
  };
  all.push(created);
  saveAllPlansRaw(all);
  return created;
}

export function updatePlanCompletion(
  planId: string,
  completed: boolean,
  timeCompleted: number | null
): void {
  const all = getAllPlansRaw();
  const idx = all.findIndex((p) => p.id === planId);
  if (idx >= 0) {
    all[idx] = { ...all[idx], completed, timeCompleted };
    saveAllPlansRaw(all);
  }
}

export function deletePlan(planId: string): void {
  const all = getAllPlansRaw().filter((p) => p.id !== planId);
  saveAllPlansRaw(all);
}

// ----- Workout Results -----

function getAllResultsRaw(): WorkoutResultRecord[] {
  const raw = localStorage.getItem(KEYS.RESULTS);
  if (!raw) return [];
  try {
    return JSON.parse(raw) as WorkoutResultRecord[];
  } catch {
    return [];
  }
}

function saveAllResultsRaw(results: WorkoutResultRecord[]): void {
  localStorage.setItem(KEYS.RESULTS, JSON.stringify(results));
}

export function getWorkoutResults(userId?: string | null): WorkoutResultRecord[] {
  const id = uid(userId);
  return getAllResultsRaw()
    .filter((r) => r.userId === id)
    .sort((a, b) => b.timestamp - a.timestamp);
}

export function addWorkoutResult(
  record: Omit<WorkoutResultRecord, 'id' | 'userId'>,
  userId?: string | null
): WorkoutResultRecord {
  const id = uid(userId);
  const all = getAllResultsRaw();
  const created: WorkoutResultRecord = {
    ...record,
    id: `res_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`,
    userId: id,
  };
  all.unshift(created);
  saveAllResultsRaw(all);
  return created;
}

