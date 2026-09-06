import mongoose from 'mongoose';

// ─── Level Calculation Formulas ─────────────────────────────────────────────
// Exercise Level Formula: 100 * N^2 + 150 * N - 250
export const getExerciseLevelFromXP = (xp) => {
  if (!xp || xp < 250) return 1;
  // Solve 100*N^2 + 150*N - (250 + xp) <= 0 => N = floor((-15 + sqrt(325 + 0.4*xp)) / 20)
  const n = Math.floor((-15 + Math.sqrt(325 + 0.4 * xp)) / 20);
  return Math.max(1, n);
};

export const getXPRequiredForExerciseLevel = (level) => {
  if (level <= 1) return 0;
  return 100 * Math.pow(level, 2) + 150 * level - 250;
};

// User Profile Level Formula: 250 * M^2 + 250 * M - 500
export const getProfileLevelFromXP = (totalXP) => {
  if (!totalXP || totalXP < 500) return 1;
  // Solve 250*M^2 + 250*M - (500 + totalXP) <= 0 => M = floor((-25 + sqrt(825 + 0.4*totalXP)) / 50)
  const m = Math.floor((-25 + Math.sqrt(825 + 0.4 * totalXP)) / 50);
  return Math.max(1, m);
};

export const getXPRequiredForProfileLevel = (level) => {
  if (level <= 1) return 0;
  return 250 * Math.pow(level, 2) + 250 * level - 500;
};

export const normalizeExerciseName = (rawName) => {
  const norm = (rawName || '').toLowerCase().trim();
  if (norm.includes('push')) return 'pushup';
  if (norm.includes('squat')) return 'squat';
  if (norm.includes('crunch') || norm.includes('situp') || norm.includes('sit_up') || norm.includes('sit up')) return 'crunches';
  if (norm.includes('lunge')) return 'lunges';
  if (norm.includes('jack')) return 'jumpingjacks';
  if (norm.includes('bridge') || norm.includes('dead')) return 'glutebridge';
  if (norm.includes('climber')) return 'mountainclimbers';
  if (norm.includes('knee')) return 'highknees';
  if (norm.includes('frog')) return 'froggers';
  if (norm.includes('cat') || norm.includes('cow')) return 'catcow';
  if (norm.includes('plank')) return 'plank';
  return norm;
};

// ─── Exercise Per-Rep / Per-Second XP Mapping ────────────────────────────────
export const EXERCISE_XP_MAP = {
  'pushup': { xpPerRep: 26, isDuration: false, label: 'Push-up' },
  'squat': { xpPerRep: 19, isDuration: false, label: 'Squat' },
  'crunches': { xpPerRep: 17, isDuration: false, label: 'Crunches' },
  'lunges': { xpPerRep: 20, isDuration: false, label: 'Lunges' },
  'plank': { xpPerRep: 4, isDuration: true, label: 'Plank' },
  'catcow': { xpPerRep: 3, isDuration: true, label: 'Cat-Cow' },
  'jumpingjacks': { xpPerRep: 22, isDuration: false, label: 'Jumping Jacks' },
  'highknees': { xpPerRep: 24, isDuration: false, label: 'High Knees' },
  'mountainclimbers': { xpPerRep: 24, isDuration: false, label: 'Mountain Climbers' },
  'froggers': { xpPerRep: 26, isDuration: false, label: 'Froggers' },
  'glutebridge': { xpPerRep: 14, isDuration: false, label: 'Glute Bridge' },
};

export const getXpPerRepForExercise = (exerciseName) => {
  const key = normalizeExerciseName(exerciseName);
  if (EXERCISE_XP_MAP[key]) return EXERCISE_XP_MAP[key].xpPerRep;
  return 15;
};

// ─── XP Level Table (Legacy Rank Mapping) ──────────────────────────────────
export const XP_LEVELS = [
  { level: 1,  xpRequired: 0,      rank: 'IRON' },
  { level: 2,  xpRequired: 500,    rank: 'IRON' },
  { level: 3,  xpRequired: 1500,   rank: 'BRONZE' },
  { level: 4,  xpRequired: 3000,   rank: 'BRONZE' },
  { level: 5,  xpRequired: 5000,   rank: 'SILVER' },
  { level: 6,  xpRequired: 7500,   rank: 'SILVER' },
  { level: 7,  xpRequired: 10500,  rank: 'GOLD' },
  { level: 8,  xpRequired: 14000,  rank: 'GOLD' },
  { level: 9,  xpRequired: 18000,  rank: 'PLATINUM' },
  { level: 10, xpRequired: 22500,  rank: 'PLATINUM' },
  { level: 11, xpRequired: 28000,  rank: 'DIAMOND' },
  { level: 12, xpRequired: 35000,  rank: 'DIAMOND' },
];

export const getLevelFromXP = (totalXP) => {
  const level = getProfileLevelFromXP(totalXP);
  const currentLevelXP = getXPRequiredForProfileLevel(level);
  const nextLevelXP = getXPRequiredForProfileLevel(level + 1);
  const xpInCurrentLevel = Math.max(0, totalXP - currentLevelXP);
  const xpForCurrentLevel = Math.max(1, nextLevelXP - currentLevelXP);
  const progressPct = Math.min(Math.round((xpInCurrentLevel / xpForCurrentLevel) * 100), 100);

  let rank = 'IRON';
  if (level >= 12) rank = 'ELITE';
  else if (level >= 10) rank = 'DIAMOND';
  else if (level >= 8) rank = 'PLATINUM';
  else if (level >= 6) rank = 'GOLD';
  else if (level >= 4) rank = 'SILVER';
  else if (level >= 2) rank = 'BRONZE';

  return {
    level,
    rank,
    currentLevelXP,
    nextLevelXP,
    xpToNextLevel: Math.max(0, nextLevelXP - totalXP),
    progressPct,
  };
};

// ─── XP Action Definitions ────────────────────────────────────────────────────
export const XP_ACTIONS = {
  WORKOUT_COMPLETE:    { xp: 50,  label: 'Completed a workout' },
  EXERCISE_PERFORMED:  { xp: 20,  label: 'Performed exercise' },
  FIRST_WORKOUT_TODAY: { xp: 10,  label: 'First workout of the day' },
  LONG_SESSION_30:     { xp: 30,  label: 'Long session (≥30 min)' },
  LONG_SESSION_60:     { xp: 50,  label: 'Extra-long session (≥60 min)' },
  STREAK_MILESTONE:    { xp: 20,  label: 'Streak milestone (every 3 days)' },
  WEEKLY_GOAL:         { xp: 100, label: 'Weekly goal achieved (6 days)' },
  MONTHLY_GOAL:        { xp: 200, label: 'Monthly goal achieved' },
  CHALLENGE_WIN:       { xp: 75,  label: 'Won a partner challenge' },
};

// ─── XP Log Sub-document ─────────────────────────────────────────────────────
const xpLogSchema = new mongoose.Schema({
  action: {
    type: String,
    required: true,
  },
  xpAwarded: {
    type: Number,
    required: true,
  },
  note: {
    type: String,
    default: '',
  },
  workoutId: {
    type: mongoose.Schema.Types.ObjectId,
    ref: 'Workout',
    default: null,
  },
}, { timestamps: true, _id: true });

// ─── Exercise XP Sub-document ────────────────────────────────────────────────
const exerciseXpSchema = new mongoose.Schema({
  exerciseName: {
    type: String,
    required: true,
  },
  totalReps: {
    type: Number,
    default: 0,
  },
  totalXP: {
    type: Number,
    default: 0,
  },
  level: {
    type: Number,
    default: 1,
  },
}, { _id: false });

// ─── XP Schema ───────────────────────────────────────────────────────────────
const xpSchema = new mongoose.Schema({
  userId: {
    type: mongoose.Schema.Types.ObjectId,
    ref: 'User',
    required: true,
    unique: true,
  },
  totalXP: {
    type: Number,
    default: 0,
    min: 0,
  },
  level: {
    type: Number,
    default: 1,
  },
  rank: {
    type: String,
    default: 'IRON',
  },
  weeklyXP: {
    type: Number,
    default: 0,
  },
  monthlyXP: {
    type: Number,
    default: 0,
  },
  exerciseXP: {
    type: [exerciseXpSchema],
    default: [],
  },
  weeklyXPResetAt: {
    type: Date,
    default: null,
  },
  monthlyXPResetAt: {
    type: Date,
    default: null,
  },
  weeklyGoalAwardedAt: {
    type: Date,
    default: null,
  },
  monthlyGoalAwardedAt: {
    type: Date,
    default: null,
  },
  lastWorkoutDate: {
    type: Date,
    default: null,
  },
  xpLogs: {
    type: [xpLogSchema],
    default: [],
  },
}, { timestamps: true });

xpSchema.index({ totalXP: -1 });

const XP = mongoose.model('XP', xpSchema);
export default XP;
