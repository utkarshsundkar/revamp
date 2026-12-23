export type TabId = 'home' | 'cards' | 'progress' | 'profile';

export type ScreenRoute =
  | { name: 'home' }
  | { name: 'cards' }
  | { name: 'card-detail'; exerciseName: string; index: number }
  | { name: 'plan-builder'; exerciseName?: string; caloriesPerRep?: number }
  | { name: 'workout'; exerciseName?: string; targetReps?: number; planId?: string }
  | {
      name: 'workout-completed';
      summary: {
        timer: string;
        durationMin: number;
        items: { exerciseName: string; displayName: string; reps: number; isDuration: boolean; calories: number; xp: number }[];
        totalCalories: number;
        totalXp: number;
      };
    }
  | { name: 'workout-cancelled' }
  | { name: 'progress' }
  | { name: 'profile' };

export interface ExerciseInfo {
  id: number;
  name: string;
  classId: string;
  calorie: number;
  level: 'Beginner' | 'Intermediate' | 'Advance';
  imageUrl: string;
  fallbackImage: string;
  slideshowUrls: string[];
  subtitle: string;
  strengthBars: number; // out of 5
  controlBars: number;  // out of 5
  focusBars: number;    // out of 5
  muscles: [string, string];
  nextUnlockTitle: string;
  nextUnlockDesc: string;
  about: string;
  isDuration: boolean;
}

export interface WorkoutPlan {
  id: string;
  userId: string;
  exercise: string;
  calories: number;
  repeatCount: number;
  selectedDays: string[]; // e.g. ['Monday', 'Wednesday']
  completed: boolean;
  timeCompleted: number | null;
}

export interface WorkoutResultRecord {
  id: string;
  userId: string;
  exerciseName: string; // classId or displayName
  repeatedCount: number;
  confidence: number;
  timestamp: number;
  calorie: number;
  workoutTimeInMin: number;
}

export interface UserProfile {
  id: string;
  username: string;
  email: string;
  isPremium?: boolean;
  isPaid?: boolean;
  trialActivated?: boolean;
  trialEndDate?: string;
  premiumType?: string | null;
  onboardingCompleted?: boolean;
  createdAt?: string;
  isGuest?: boolean;
}

export interface UserMetrics {
  age: number;
  heightCm: number;
  weightKg: number;
  gender: 'Male' | 'Female' | 'Other';
  fitnessLevel: 'beginner' | 'intermediate' | 'advanced';
}

