export function getMetValue(exerciseName: string): number {
  const name = exerciseName.toLowerCase().trim();
  if (name.includes('push')) return 8.0;
  if (name.includes('squat')) return 5.0;
  if (name.includes('crunch') || name.includes('situp')) return 4.3;
  if (name.includes('lunge')) return 6.0;
  if (name.includes('jack')) return 8.0;
  if (name.includes('bridge')) return 4.0;
  if (name.includes('climber')) return 8.0;
  if (name.includes('knee')) return 8.0;
  if (name.includes('frog')) return 8.0;
  if (name.includes('plank')) return 3.8;
  if (name.includes('cat') || name.includes('cow')) return 2.8;
  if (name.includes('shoulder')) return 6.0;
  if (name.includes('tree')) return 2.5;
  return 5.0;
}

export function calculateCalories(
  exerciseName: string,
  reps: number,
  durationInMin: number,
  weightKg: number
): number {
  const met = getMetValue(exerciseName);
  const validWeight = weightKg > 0 ? weightKg : 70.0;
  const effectiveDuration =
    durationInMin > 0.05 ? durationInMin : (reps * 2.5) / 60.0;

  if (effectiveDuration <= 0) return 0;
  const calories = ((met * 3.5 * validWeight) / 200.0) * effectiveDuration;
  return Math.round(calories * 10) / 10;
}

