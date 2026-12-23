interface ExerciseXpInfo {
  xpPerRep: number;
  isDuration: boolean;
}

const EXERCISE_MAP: Record<string, ExerciseXpInfo> = {
  pushup: { xpPerRep: 26, isDuration: false },
  squat: { xpPerRep: 19, isDuration: false },
  crunches: { xpPerRep: 17, isDuration: false },
  lunges: { xpPerRep: 20, isDuration: false },
  plank: { xpPerRep: 4, isDuration: true },
  catcow: { xpPerRep: 3, isDuration: true },
  jumpingjacks: { xpPerRep: 22, isDuration: false },
  highknees: { xpPerRep: 24, isDuration: false },
  mountainclimbers: { xpPerRep: 24, isDuration: false },
  froggers: { xpPerRep: 26, isDuration: false },
  glutebridge: { xpPerRep: 14, isDuration: false },
  shoulderpress: { xpPerRep: 18, isDuration: false },
  treeyoga: { xpPerRep: 3, isDuration: true },
};

export const ALL_XP_EXERCISE_KEYS = Object.keys(EXERCISE_MAP);

export function normalizeExerciseName(rawName: string): string {
  const norm = rawName.toLowerCase().trim();
  if (norm.includes('push')) return 'pushup';
  if (norm.includes('squat')) return 'squat';
  if (norm.includes('crunch') || norm.includes('situp') || norm.includes('sit_up') || norm.includes('sit up'))
    return 'crunches';
  if (norm.includes('lunge')) return 'lunges';
  if (norm.includes('jack')) return 'jumpingjacks';
  if (norm.includes('bridge') || norm.includes('dead')) return 'glutebridge';
  if (norm.includes('climber')) return 'mountainclimbers';
  if (norm.includes('knee')) return 'highknees';
  if (norm.includes('frog')) return 'froggers';
  if (norm.includes('cat') || norm.includes('cow')) return 'catcow';
  if (norm.includes('plank')) return 'plank';
  if (norm.includes('shoulder')) return 'shoulderpress';
  if (norm.includes('tree')) return 'treeyoga';
  return norm;
}

export function getXpPerRep(exerciseName: string): number {
  const key = normalizeExerciseName(exerciseName);
  return EXERCISE_MAP[key]?.xpPerRep ?? 15;
}

export function isDurationExercise(exerciseName: string): boolean {
  const key = normalizeExerciseName(exerciseName);
  return EXERCISE_MAP[key]?.isDuration ?? false;
}

export function getExerciseLevel(xp: number): number {
  if (xp < 250) return 1;
  const n = Math.floor((-15.0 + Math.sqrt(325.0 + 0.4 * xp)) / 20.0);
  return Math.max(1, n);
}

export function getXpRequiredForExerciseLevel(level: number): number {
  if (level <= 1) return 0;
  return Math.floor(100 * level * level + 150 * level - 250);
}

export function getProfileLevel(totalXp: number): number {
  if (totalXp < 500) return 1;
  const m = Math.floor((-25.0 + Math.sqrt(825.0 + 0.4 * totalXp)) / 50.0);
  return Math.max(1, m);
}

export function getXpRequiredForProfileLevel(level: number): number {
  if (level <= 1) return 0;
  return Math.floor(250 * level * level + 250 * level - 500);
}

export function calculateEarnedXp(exerciseName: string, count: number): number {
  const perRep = getXpPerRep(exerciseName);
  return Math.max(0, count * perRep);
}

