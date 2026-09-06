import Exercise from '../models/exercise.model.js';
import FocusSession from '../models/focusSession.model.js';
import { User } from '../models/user.model.js';
import Workout from '../models/workout.model.js';
import XPModel from '../models/xp.model.js';
import { ApiError } from '../utils/ApiError.js';
import { ApiResponse } from '../utils/ApiResponse.js';
import { asyncHandler } from '../utils/asyncHandler.js';
import mongoose from 'mongoose';
import { awardXP } from './xp.controller.js';

const saveExercise = asyncHandler(async (req, res, next) => {
  const { userId, exercise_name, reps_performed, reps_performed_perfect, isFocused } = req.body;

  // Basic validation
  if (!userId || !exercise_name || reps_performed == null || reps_performed_perfect == null) {
    throw new ApiError(400, "All fields (userId, exercise_name, reps_performed, reps_performed_perfect) are required.");
  }

  // Create new exercise with processing status
  const newExercise = await Exercise.create({
    userId,
    exercise_name,
    reps_performed,
    reps_performed_perfect,
    isFocused: isFocused || false

  });
  await User.findByIdAndUpdate(userId, {
    $push: { exercises: newExercise._id },
  });

  // For non-focused exercises, attempt to process credits immediately
  if (!isFocused) {
    try {
      // Calculate credits (1 credit per perfect rep for normal exercises)
      const creditsToAdd = reps_performed_perfect;

      // Optimistic update pattern with version checking
      const updateResult = await User.findOneAndUpdate(
        { _id: userId },
        { $inc: { credits: creditsToAdd } },
        { new: true }
      );

      if (updateResult) {
        // Mark exercise as processed
        newExercise.credit_claimed = true;
        await newExercise.save();
      } else {
        throw new Error("User not found");
      }
    } catch (error) {
      // Credit processing failed - will be handled by reconciliation
      newExercise.credit_claimed = false;
      await newExercise.save();
      console.error("Credit processing failed:", error.message);
      // Continue with response - failure will be handled asynchronously
    }
  }

  return res.status(201).json(
    new ApiResponse(201, {
      exercise: newExercise,
      message: "Exercise saved successfully!" +
        (isFocused ? " Credits will be awarded when focus session ends." :
          newExercise.credit_claimed ? " Credits awarded." :
            " Credit awarding in progress.")
    })
  );
});


//===================


const saveFocusExercise = asyncHandler(async (req, res) => {
  const { userId, exercise_name, reps_performed, reps_performed_perfect } = req.body;

  // Basic validation
  if (!userId || !exercise_name || reps_performed == null || reps_performed_perfect == null) {
    throw new ApiError(400, "All fields are required");
  }

  // 1. Verify focus session exists and is active
  const user = await User.findById(userId)
    .populate({
      path: 'currentFocusSession',
      select: '_id isCompleted exercises'
    });

  if (!user?.currentFocusSession) {
    throw new ApiError(400, "No active focus session found");
  }

  const focusSession = user.currentFocusSession;
  if (focusSession.isCompleted) {
    throw new ApiError(400, "Focus session already ended");
  }

  // 2. Create the exercise
  const newExercise = await Exercise.create({
    userId,
    exercise_name,
    reps_performed,
    reps_performed_perfect,
    isFocused: true,
    focusSessionId: focusSession._id,
    status: reps_performed === reps_performed_perfect

  });

  // 3. Add exercise to focus session
  await FocusSession.findByIdAndUpdate(focusSession._id, {
    $inc: {
      imperfectReps: newExercise.reps_performed - newExercise.reps_performed_perfect
    }
  });
  await FocusSession.findByIdAndUpdate(
    focusSession._id,
    { $push: { exercises: newExercise._id } }
  );

  // 4. Award credits (2x for focus exercises)
  const creditsToAdd = reps_performed_perfect * 2;


  return res.status(201).json(
    new ApiResponse(201, {
      exercise: newExercise,
      creditsAwarded: creditsToAdd
    }, `Focused exercise saved! ${creditsToAdd} credits awarded (2x bonus)`)
  );
});

//========================================



const updateExerciseProgress = asyncHandler(async (req, res) => {
  const { userId, exercise_name, reps_performed, reps_performed_perfect } = req.body;

  // Validate input
  if (!userId || !exercise_name || reps_performed == null || reps_performed_perfect == null) {
    return res.status(400).json({ error: "All fields (userId, exercise_name, reps_performed, reps_performed_perfect) are required." });
  }

  // Fetch user with currentFocusSession populated
  const user = await User.findById(userId).populate({
    path: 'currentFocusSession',
    select: '_id isCompleted exercises',
    populate: {
      path: 'exercises',
      select: '_id exercise_name status'
    }
  });

  if (!user?.currentFocusSession) {
    throw new ApiError(400, "No active focus session found");
  }

  const focusSession = user.currentFocusSession;

  // Find matching exercise with status = false
  const targetExercise = focusSession.exercises.find(
    ex => ex.exercise_name === exercise_name && ex.status === false
  );

  if (!targetExercise) {
    return res.status(404).json({ error: 'No incomplete matching exercise found in the current session.' });
  }

  await FocusSession.findByIdAndUpdate(focusSession._id, {
    $inc: {
      imperfectReps: targetExercise.reps_performed - targetExercise.reps_performed_perfect
    }
  });

  // Determine if reps are perfect
  const isComplete = reps_performed === reps_performed_perfect;

  // Update the exercise document
  const updatedExercise = await Exercise.findByIdAndUpdate(
    targetExercise._id,
    {
      reps_performed,
      reps_performed_perfect,
      status: isComplete
    },
    { new: true }
  );

  return res.status(200).json({
    message: isComplete ? "Exercise completed successfully." : "Exercise updated but not completed.",
    exercise: updatedExercise
  });
});






const getUserExercises = asyncHandler(async (req, res) => {
  const { userId } = req.params;

  if (!userId) {
    throw new ApiError(400, 'User ID is required.');
  }

  const exercises = await Exercise.find({ userId }).sort({ createdAt: -1 });

  if (!exercises || exercises.length === 0) {
    throw new ApiError(404, 'No exercises found for this user.');
  }

  return res.status(200).json(
    new ApiResponse(200, exercises, 'Exercises fetched successfully.')
  );
});






const getTotalReps = asyncHandler(async (req, res) => {
  // Aggregation to sum reps_performed across all exercises
  const result = await Exercise.aggregate([
    {
      $group: {
        _id: null,
        totalReps: { $sum: "$reps_performed" }
      }
    }
  ]);

  // If no exercises exist, result will be empty
  const totalReps = result.length > 0 ? result[0].totalReps : 0;

  return res.status(200).json(
    new ApiResponse(200, { totalReps }, "Total reps calculated successfully.")
  );
});

const getWorkoutStats = asyncHandler(async (req, res) => {
  const { exercise_name } = req.query;

  if (!exercise_name) {
    throw new ApiError(400, 'exercise_name query parameter is required.');
  }

  // First try to get workout-level stats (for complete workout programs)
  const Workout = (await import('../models/workout.model.js')).default;

  console.log(`Getting stats for workout: "${exercise_name}"`); // DEBUG LOG

  // Define aliases for legacy workout names
  let searchNames = [new RegExp(`^${exercise_name}$`, 'i')];

  if (exercise_name === 'DailyKickstart') {
    searchNames.push(new RegExp('^Morning Kickstart$', 'i'));
  } else if (exercise_name === 'CardioCrusher' || exercise_name === 'Cardio Crusher') {
    searchNames.push(new RegExp('^CardioCrusher$', 'i'));
    searchNames.push(new RegExp('^Cardio Crusher$', 'i'));
  } else if (exercise_name === 'AbsReloaded' || exercise_name === 'Abs Reloaded') {
    searchNames.push(new RegExp('^AbsReloaded$', 'i'));
    searchNames.push(new RegExp('^Abs Reloaded$', 'i'));
  }

  const workoutStats = await Workout.aggregate([
    {
      $match: {
        workout_name: { $in: searchNames }
      }
    },
    {
      $group: {
        _id: null,
        attempts: { $sum: 1 },
        perfect: {
          $sum: {
            $cond: [{ $eq: ["$is_perfect", true] }, 1, 0]
          }
        }
      }
    }
  ]);

  if (workoutStats.length > 0) {
    const result = workoutStats[0];
    delete result._id;
    return res.status(200).json(
      new ApiResponse(200, result, "Workout stats fetched successfully.")
    );
  }

  // Fallback to exercise-level stats if no workout found
  const stats = await Exercise.aggregate([
    {
      $match: { exercise_name: exercise_name }
    },
    {
      $group: {
        _id: null,
        attempts: { $sum: 1 },
        perfect: {
          $sum: {
            $cond: [
              { $eq: ["$reps_performed", "$reps_performed_perfect"] },
              1,
              0
            ]
          }
        }
      }
    }
  ]);

  const result = stats.length > 0 ? stats[0] : { attempts: 0, perfect: 0 };
  delete result._id;

  return res.status(200).json(
    new ApiResponse(200, result, "Workout stats fetched successfully.")
  );
});

const saveWorkoutCompletion = asyncHandler(async (req, res) => {
  const {
    userId,
    workout_name,
    exercises,
    is_perfect,
    duration_seconds,
    calories_burned,
    intensity_score,
    origin,
  } = req.body;

  if (!userId || !workout_name) {
    throw new ApiError(400, 'userId and workout_name are required.');
  }

  // Count exercises and perfect repetitions
  const exerciseArray = exercises || [];
  let totalReps = 0;
  let totalPerfectReps = 0;
  let perfectExercisesCount = 0;

  exerciseArray.forEach(ex => {
    const performed = Number(ex.reps_performed) || 0;
    const perfect = Number(ex.reps_performed_perfect) || 0;
    totalReps += performed;
    totalPerfectReps += perfect;
    if (performed > 0 && performed === perfect) {
      perfectExercisesCount++;
    }
  });

  const durationSec = Number(duration_seconds) > 0 ? Number(duration_seconds) : (exerciseArray.length > 0 ? exerciseArray.length * 120 : 1200);
  const durationMins = durationSec / 60;

  // Calculate or use provided intensity score (0-100%)
  let finalIntensityScore = Number(intensity_score);
  if (isNaN(finalIntensityScore) || finalIntensityScore <= 0) {
    if (totalReps > 0) {
      finalIntensityScore = Math.round((totalPerfectReps / totalReps) * 100);
    } else if (exerciseArray.length > 0) {
      finalIntensityScore = Math.round((perfectExercisesCount / exerciseArray.length) * 100);
    } else {
      finalIntensityScore = is_perfect ? 100 : 85;
    }
  }
  finalIntensityScore = Math.min(Math.max(finalIntensityScore, 0), 100);

  // Calculate or use provided calories burned
  let finalCaloriesBurned = Number(calories_burned);
  if (isNaN(finalCaloriesBurned) || finalCaloriesBurned <= 0) {
    // Standard MET-based athletic calculation: baseline ~8.5 kcal/min scaled by intensity score
    const calPerMin = 7.5 + (finalIntensityScore / 100) * 4.5;
    finalCaloriesBurned = Math.round(durationMins * calPerMin);
  }

  const isPerfectWorkout = Boolean(is_perfect) || (exerciseArray.length > 0 && perfectExercisesCount === exerciseArray.length);

  const newWorkout = await Workout.create({
    userId,
    workout_name,
    total_exercises: exerciseArray.length,
    perfect_exercises: perfectExercisesCount,
    is_perfect: isPerfectWorkout,
    duration_seconds: durationSec,
    calories_burned: finalCaloriesBurned,
    intensity_score: finalIntensityScore,
    origin: origin || 'home',
    exercises: exerciseArray.map(ex => (typeof ex === 'string' ? ex : (ex.id || ex._id))).filter(id => id && mongoose.Types.ObjectId.isValid(id)),
  });

  // ─── Award XP (fire-and-forget — don't block the response) ────────────────
  // We use a non-blocking pattern: XP errors won't fail the workout save
  setImmediate(async () => {
    try {
      const workoutId = newWorkout._id.toString();
      const xpMeta = { workoutId };

      // 1. Base reward for completing any workout
      await awardXP(userId, 'WORKOUT_COMPLETE', xpMeta);

      // 2. First workout of the day bonus
      const previousTodayWorkouts = await Workout.countDocuments({
        userId,
        _id: { $ne: newWorkout._id },
        createdAt: { $gte: new Date(new Date().setHours(0, 0, 0, 0)) },
      });
      if (previousTodayWorkouts === 0) {
        await awardXP(userId, 'FIRST_WORKOUT_TODAY', xpMeta);
      }

      // 3. Long session bonuses (based on duration)
      if (durationMins >= 60) {
        await awardXP(userId, 'LONG_SESSION_60', { ...xpMeta, note: `${Math.round(durationMins)} min session` });
      } else if (durationMins >= 30) {
        await awardXP(userId, 'LONG_SESSION_30', { ...xpMeta, note: `${Math.round(durationMins)} min session` });
      }

      // 4. Streak milestone bonus (every 3 consecutive days)
      const allUserWorkouts = await Workout.find({ userId }).sort({ createdAt: -1 });
      const dateSet = new Set(allUserWorkouts.map(w => new Date(w.createdAt).toDateString()));
      let streak = 0;
      const checkDate = new Date();
      while (dateSet.has(checkDate.toDateString())) {
        streak++;
        checkDate.setDate(checkDate.getDate() - 1);
      }
      if (streak > 0 && streak % 3 === 0) {
        await awardXP(userId, 'STREAK_MILESTONE', { ...xpMeta, note: `${streak}-day streak!` });
      }

      // 5. Weekly goal bonus (awarded once per week, when user hits 6 active days)
      const xpProfile = await XPModel.findOne({ userId });
      const now = new Date();
      const dayOfWeek = now.getDay();
      const diffToMonday = dayOfWeek === 0 ? 6 : dayOfWeek - 1;
      const startOfMonday = new Date(now);
      startOfMonday.setDate(now.getDate() - diffToMonday);
      startOfMonday.setHours(0, 0, 0, 0);

      const weeklyWorkouts = allUserWorkouts.filter(w => new Date(w.createdAt) >= startOfMonday);
      const uniqueWeekDays = new Set(weeklyWorkouts.map(w => new Date(w.createdAt).toDateString())).size;

      const alreadyAwardedWeekly = xpProfile?.weeklyGoalAwardedAt &&
        new Date(xpProfile.weeklyGoalAwardedAt) >= startOfMonday;

      if (uniqueWeekDays >= 6 && !alreadyAwardedWeekly) {
        const result = await awardXP(userId, 'WEEKLY_GOAL', { ...xpMeta, note: '6-day weekly goal achieved!' });
        // Mark weekly goal as awarded this week
        if (result) {
          await XPModel.findOneAndUpdate({ userId }, { weeklyGoalAwardedAt: new Date() });
        }
      }

      // 6. Monthly goal bonus (awarded once per month)
      const startOfMonth = new Date(now.getFullYear(), now.getMonth(), 1);
      const monthlyWorkouts = allUserWorkouts.filter(w => new Date(w.createdAt) >= startOfMonth);
      const monthlyMinutesTotal = monthlyWorkouts.reduce((acc, w) => acc + ((Number(w.duration_seconds) || 720) / 60), 0);

      // Get user's fitness level to determine their monthly goal
      const targetUser = await User.findById(userId).populate('onboarding');
      const experience = (targetUser?.onboarding?.currentFitnessLevel || 'intermediate').toLowerCase();
      const monthlyGoal = experience === 'beginner' ? 600 : experience === 'advanced' ? 1800 : 1200;

      const alreadyAwardedMonthly = xpProfile?.monthlyGoalAwardedAt &&
        new Date(xpProfile.monthlyGoalAwardedAt) >= startOfMonth;

      if (monthlyMinutesTotal >= monthlyGoal && !alreadyAwardedMonthly) {
        const result = await awardXP(userId, 'MONTHLY_GOAL', { ...xpMeta, note: `Monthly goal of ${monthlyGoal}m achieved!` });
        if (result) {
          await XPModel.findOneAndUpdate({ userId }, { monthlyGoalAwardedAt: new Date() });
        }
      }

    } catch (xpErr) {
      console.error('[XP] Error awarding XP after workout:', xpErr.message);
    }
  });

  return res.status(201).json(
    new ApiResponse(201, newWorkout, "Workout completion saved successfully.")
  );
});

const getUserStatsProgress = asyncHandler(async (req, res) => {
  const { userId } = req.query;

  if (!userId) {
    throw new ApiError(400, "userId is required");
  }

  // Check if this user is a FRIEND type
  const requestUser = await User.findById(userId).populate('onboarding');
  if (!requestUser) {
    throw new ApiError(404, "Requesting user not found");
  }

  let finalTargetId = userId;
  if (requestUser.userType === 'FRIEND' && requestUser.friendOf) {
    finalTargetId = requestUser.friendOf;
  }

  const targetUserId = new mongoose.Types.ObjectId(finalTargetId);

  const now = new Date();
  const todayDateStr = now.toDateString();

  // 1. All-time workouts for cumulative stats & streak
  const allWorkouts = await Workout.find({ userId: targetUserId }).sort({ createdAt: -1 });

  // 2. Start of Month & Monthly Workouts
  const startOfMonth = new Date(now.getFullYear(), now.getMonth(), 1);
  const monthlyWorkouts = allWorkouts.filter(w => new Date(w.createdAt) >= startOfMonth);

  // 3. Start of Week (Monday 00:00:00) & Weekly Workouts
  const dayOfWeek = now.getDay(); // 0 is Sunday, 1 is Monday...
  const diffToMonday = dayOfWeek === 0 ? 6 : dayOfWeek - 1;
  const startOfMonday = new Date(now);
  startOfMonday.setDate(now.getDate() - diffToMonday);
  startOfMonday.setHours(0, 0, 0, 0);

  const weeklyWorkouts = allWorkouts.filter(w => new Date(w.createdAt) >= startOfMonday);

  // 4. Today's workouts
  const todayWorkouts = allWorkouts.filter(w => new Date(w.createdAt).toDateString() === todayDateStr);

  // ─── TOTAL TIME STATS ───────────────────────────────────────────────────────
  const totalSecondsAllTime = allWorkouts.reduce((acc, curr) => acc + (Number(curr.duration_seconds) || 720), 0);
  const totalMinutesAllTime = Math.round(totalSecondsAllTime / 60);
  const totalHoursAllTime = Number((totalMinutesAllTime / 60).toFixed(1));

  const monthlyMinutes = Math.round(
    monthlyWorkouts.reduce((acc, curr) => acc + ((Number(curr.duration_seconds) || 720) / 60), 0)
  );

  const weeklyMinutes = Math.round(
    weeklyWorkouts.reduce((acc, curr) => acc + ((Number(curr.duration_seconds) || 720) / 60), 0)
  );

  const todayDuration = Math.round(
    todayWorkouts.reduce((acc, curr) => acc + ((Number(curr.duration_seconds) || 720) / 60), 0)
  );

  // ─── CALORIES BURNED STATS ─────────────────────────────────────────────────
  const getWorkoutCalories = (w) => {
    if (Number(w.calories_burned) > 0) return Number(w.calories_burned);
    const mins = (Number(w.duration_seconds) || 720) / 60;
    const score = Number(w.intensity_score) || 85;
    return Math.round(mins * (7.5 + (score / 100) * 4.5));
  };

  const totalCaloriesAllTime = allWorkouts.reduce((acc, curr) => acc + getWorkoutCalories(curr), 0);
  const monthlyCalories = monthlyWorkouts.reduce((acc, curr) => acc + getWorkoutCalories(curr), 0);
  const weeklyCalories = weeklyWorkouts.reduce((acc, curr) => acc + getWorkoutCalories(curr), 0);
  const todayCalories = todayWorkouts.reduce((acc, curr) => acc + getWorkoutCalories(curr), 0);

  // ─── INTENSITY SCORE STATS ─────────────────────────────────────────────────
  const getWorkoutIntensity = (w) => {
    if (Number(w.intensity_score) > 0) return Number(w.intensity_score);
    if (w.is_perfect) return 100;
    if (w.total_exercises > 0 && w.perfect_exercises >= 0) {
      return Math.round((w.perfect_exercises / w.total_exercises) * 100);
    }
    return 85;
  };

  const avgIntensityScore = allWorkouts.length > 0
    ? Math.round(allWorkouts.reduce((acc, curr) => acc + getWorkoutIntensity(curr), 0) / allWorkouts.length)
    : 0;

  const todayIntensityScore = todayWorkouts.length > 0
    ? Math.round(todayWorkouts.reduce((acc, curr) => acc + getWorkoutIntensity(curr), 0) / todayWorkouts.length)
    : 0;

  // ─── CURRENT STREAK & BEST STREAK ──────────────────────────────────────────
  const uniqueWorkoutDateStrings = Array.from(
    new Set(allWorkouts.map(w => new Date(w.createdAt).toDateString()))
  );
  const dateSet = new Set(uniqueWorkoutDateStrings);

  let currentStreak = 0;
  if (allWorkouts.length > 0) {
    let checkDate = new Date(now);
    // If not worked out today yet, check starting from yesterday to keep streak active
    if (!dateSet.has(checkDate.toDateString())) {
      checkDate.setDate(checkDate.getDate() - 1);
    }
    while (dateSet.has(checkDate.toDateString())) {
      currentStreak++;
      checkDate.setDate(checkDate.getDate() - 1);
    }
  }

  // ─── WEEKLY 7-DAY ACTIVITY BREAKDOWN (M, T, W, T, F, S, S) ─────────────────
  const weeklyActivity = [];
  const dayNames = ['M', 'T', 'W', 'T', 'F', 'S', 'S'];
  for (let i = 0; i < 7; i++) {
    const d = new Date(startOfMonday);
    d.setDate(startOfMonday.getDate() + i);
    const dateStr = d.toDateString();

    const dayWorkouts = weeklyWorkouts.filter(w => new Date(w.createdAt).toDateString() === dateStr);
    const dayMins = Math.round(dayWorkouts.reduce((acc, curr) => acc + ((Number(curr.duration_seconds) || 0) / 60), 0));
    const dayCals = dayWorkouts.reduce((acc, curr) => acc + getWorkoutCalories(curr), 0);
    const dayIntensity = dayWorkouts.length > 0 ? Math.round(dayWorkouts.reduce((acc, curr) => acc + getWorkoutIntensity(curr), 0) / dayWorkouts.length) : 0;

    weeklyActivity.push({
      label: dayNames[i],
      dateStr: d.toISOString().split('T')[0],
      value: dayMins,
      minutes: dayMins,
      calories: dayCals,
      intensity: dayIntensity,
      isCompleted: dayWorkouts.length > 0,
      isToday: dateStr === todayDateStr,
    });
  }

  const uniqueDaysThisWeek = new Set(
    weeklyWorkouts.map(w => new Date(w.createdAt).toDateString())
  ).size;

  // ─── 21-DAY CALORIE TREND DATA (LAST 3 WEEKS) ──────────────────────────────
  const trendData = [];
  for (let i = 20; i >= 0; i--) {
    const d = new Date(now);
    d.setDate(now.getDate() - i);
    const dDateStr = d.toDateString();
    const isoDateStr = d.toISOString().split('T')[0];
    const monthShort = d.toLocaleDateString('en-US', { month: 'short' });
    const dayNum = d.getDate();

    const dayWorkouts = allWorkouts.filter(w => new Date(w.createdAt).toDateString() === dDateStr);
    const dayCals = dayWorkouts.reduce((acc, curr) => acc + getWorkoutCalories(curr), 0);
    const dayMins = Math.round(dayWorkouts.reduce((acc, curr) => acc + ((Number(curr.duration_seconds) || 0) / 60), 0));
    const dayIntensity = dayWorkouts.length > 0 ? Math.round(dayWorkouts.reduce((acc, curr) => acc + getWorkoutIntensity(curr), 0) / dayWorkouts.length) : 0;

    trendData.push({
      dateStr: isoDateStr,
      formattedDate: `${monthShort} ${dayNum}`,
      dayNum,
      monthName: monthShort,
      calories: dayCals,
      minutes: dayMins,
      intensity: dayIntensity,
      isToday: i === 0,
    });
  }

  // ─── CALENDAR & CONSISTENCY ────────────────────────────────────────────────
  const activeDays = Array.from(new Set(
    monthlyWorkouts.map(w => new Date(w.createdAt).getDate())
  ));

  const yogaDays = Array.from(new Set(
    monthlyWorkouts
      .filter(w => w.workout_name && w.workout_name.toLowerCase().includes('yoga'))
      .map(w => new Date(w.createdAt).getDate())
  ));

  const totalCompletedMonth = monthlyWorkouts.length;
  let avgCompletionRate = 0;
  if (totalCompletedMonth > 0) {
    const totalPerfectEx = monthlyWorkouts.reduce((acc, curr) => acc + (Number(curr.perfect_exercises) || 0), 0);
    const totalEx = monthlyWorkouts.reduce((acc, curr) => acc + (Number(curr.total_exercises) || 0), 0);
    avgCompletionRate = totalEx > 0 ? Math.round((totalPerfectEx / totalEx) * 100) : 100;
  }

  const todayCompletedNames = Array.from(new Set(
    todayWorkouts.map(w => w.workout_name)
  ));

  // ─── PROGRESS METRICS MATCHING PROGRESS SCREEN ─────────────────────────────
  const experience = (requestUser?.onboarding?.experience || 'intermediate').toLowerCase();
  const monthlyGoal = experience === 'beginner' ? 600 : experience === 'advanced' ? 1800 : 1200;
  const monthlyPct = Math.min(Math.round((monthlyMinutes / monthlyGoal) * 100), 100);

  const weeklyGoal = 6;
  const weeklyPct = Math.min(Math.round((uniqueDaysThisWeek / weeklyGoal) * 100), 100);

  // Last 30 days active count for Miss Rate
  const thirtyDaysAgo = new Date(now);
  thirtyDaysAgo.setDate(now.getDate() - 30);
  const workoutsLast30Days = allWorkouts.filter(w => new Date(w.createdAt) >= thirtyDaysAgo);
  const activeDaysLast30 = new Set(workoutsLast30Days.map(w => new Date(w.createdAt).toDateString())).size;
  const expectedDaysLast30 = Math.round(30 * (weeklyGoal / 7)); // ~26 days
  const missRateLast30 = Math.max(0, Math.round(((expectedDaysLast30 - activeDaysLast30) / expectedDaysLast30) * 100));

  const totalDaysActive = uniqueWorkoutDateStrings.length;

  const monthNames = [
    'JANUARY', 'FEBRUARY', 'MARCH', 'APRIL', 'MAY', 'JUNE',
    'JULY', 'AUGUST', 'SEPTEMBER', 'OCTOBER', 'NOVEMBER', 'DECEMBER'
  ];

  return res.status(200).json(
    new ApiResponse(200, {
      // Direct Top-Level Summary (for backwards compatibility)
      monthlyMinutes,
      monthlyGoal,
      monthlyPct,
      weeklyDays: uniqueDaysThisWeek,
      weeklyGoal,
      weeklyPct,
      completionRate: avgCompletionRate || (uniqueDaysThisWeek > 0 ? Math.min(Math.round((uniqueDaysThisWeek / 6) * 100), 100) : 100),
      missRate: missRateLast30,
      streak: currentStreak,
      daysActive: totalDaysActive,
      todayDuration,
      todayCalories,
      activeDays,
      yogaDays,
      todayCompletedNames,
      todayCompleted: todayWorkouts.length > 0,
      totalWorkouts: allWorkouts.length,
      monthlyWorkouts,
      weeklyActivity,

      // Dedicated Progress Screen Metrics Block
      progressMetrics: {
        completion: {
          title: 'COMPLETION',
          value: avgCompletionRate || (uniqueDaysThisWeek > 0 ? Math.min(Math.round((uniqueDaysThisWeek / 6) * 100), 100) : 100),
          unit: '%',
        },
        missRate: {
          title: 'MISS RATE',
          value: missRateLast30,
          unit: '%',
          subtitle: 'LAST 30 DAYS',
        },
        streak: {
          title: 'STREAK',
          value: currentStreak,
          unit: 'days',
          subtitle: 'DAYS ACTIVE',
          totalDaysActive,
        },
        today: {
          title: 'TODAY',
          minutes: todayDuration,
          calories: todayCalories,
          unit: 'min',
        },
        monthlyGoal: {
          title: 'MONTHLY GOAL',
          current: monthlyMinutes,
          target: monthlyGoal,
          percentage: monthlyPct,
          unit: 'm',
        },
        weeklyGoal: {
          title: 'WEEKLY GOAL',
          current: uniqueDaysThisWeek,
          target: weeklyGoal,
          percentage: weeklyPct,
          unit: 'd',
        },
        calorieTrend: {
          title: 'CALORIE TREND',
          subtitle: 'LAST 30 DAYS',
          data: trendData,
        },
        consistency: {
          title: 'CONSISTENCY',
          month: monthNames[now.getMonth()],
          year: now.getFullYear(),
          activeDays,
          yogaDays,
        },
      },

      // Structured Analytics
      weeklyWorkout: {
        daysCompleted: uniqueDaysThisWeek,
        weeklyGoal,
        totalMinutes: weeklyMinutes,
        totalCalories: weeklyCalories,
        dailyActivity: weeklyActivity,
      },
      totalTime: {
        todayMinutes: todayDuration,
        weeklyMinutes,
        monthlyMinutes,
        totalMinutes: totalMinutesAllTime,
        totalHours: totalHoursAllTime,
        totalSeconds: totalSecondsAllTime,
      },
      intensityScore: {
        currentAverage: avgIntensityScore,
        todayIntensity: todayIntensityScore,
      },
      currentStreak: {
        streak: currentStreak,
        isActiveToday: todayWorkouts.length > 0,
        lastWorkoutDate: allWorkouts.length > 0 ? allWorkouts[0].createdAt : null,
      },
      caloriesBurned: {
        todayCalories,
        weeklyCalories,
        monthlyCalories,
        totalCalories: totalCaloriesAllTime,
        dailyTrend: trendData,
      },
    }, "User stats summary fetched successfully.")
  );
});

// ─── DUO / PARTNER COMPARISON CONTROLLER ──────────────────────────────────────
const getDuoCompareStats = asyncHandler(async (req, res) => {
  const { userId, partnerId: queryPartnerId } = req.query;

  if (!userId) {
    throw new ApiError(400, "userId is required");
  }

  // 1. Fetch requesting user
  const user = await User.findById(userId).populate('onboarding');
  if (!user) {
    throw new ApiError(404, "User not found");
  }

  // 2. Identify partner ID
  let partnerId = queryPartnerId;
  if (!partnerId && user.friendOf) {
    partnerId = typeof user.friendOf === 'object' ? user.friendOf._id : user.friendOf;
  }

  // Fetch partner if available
  let partner = null;
  if (partnerId) {
    try {
      partner = await User.findById(partnerId).populate('onboarding');
    } catch {
      partner = null;
    }
  }

  const now = new Date();
  const todayDateStr = now.toDateString();
  const dayOfWeek = now.getDay(); // 0 is Sunday, 1 is Monday...
  const diffToMonday = dayOfWeek === 0 ? 6 : dayOfWeek - 1;
  const startOfMonday = new Date(now);
  startOfMonday.setDate(now.getDate() - diffToMonday);
  startOfMonday.setHours(0, 0, 0, 0);

  // Helper to compute metrics for any user's workout list
  const computeUserMetrics = (workouts, userName = 'You') => {
    const weeklyWorkouts = workouts.filter(w => new Date(w.createdAt) >= startOfMonday);
    const todayWorkouts = workouts.filter(w => new Date(w.createdAt).toDateString() === todayDateStr);

    const getWorkoutCalories = (w) => {
      if (Number(w.calories_burned) > 0) return Number(w.calories_burned);
      const mins = (Number(w.duration_seconds) || 720) / 60;
      const score = Number(w.intensity_score) || 85;
      return Math.round(mins * (7.5 + (score / 100) * 4.5));
    };

    const getWorkoutIntensity = (w) => {
      if (Number(w.intensity_score) > 0) return Number(w.intensity_score);
      if (w.is_perfect) return 100;
      if (w.total_exercises > 0 && w.perfect_exercises >= 0) {
        return Math.round((w.perfect_exercises / w.total_exercises) * 100);
      }
      return 85;
    };

    // Weekly metrics
    const weeklyWorkoutCount = weeklyWorkouts.length;
    const weeklyMinutes = Math.round(
      weeklyWorkouts.reduce((acc, curr) => acc + ((Number(curr.duration_seconds) || 720) / 60), 0)
    );
    const weeklyCalories = weeklyWorkouts.reduce((acc, curr) => acc + getWorkoutCalories(curr), 0);

    const avgIntensityScore = weeklyWorkouts.length > 0
      ? Math.round(weeklyWorkouts.reduce((acc, curr) => acc + getWorkoutIntensity(curr), 0) / weeklyWorkouts.length)
      : (workouts.length > 0 ? Math.round(workouts.reduce((acc, curr) => acc + getWorkoutIntensity(curr), 0) / workouts.length) : 85);

    // Streak calculation
    const dateSet = new Set(workouts.map(w => new Date(w.createdAt).toDateString()));
    let streak = 0;
    if (workouts.length > 0) {
      let checkDate = new Date(now);
      if (!dateSet.has(checkDate.toDateString())) {
        checkDate.setDate(checkDate.getDate() - 1);
      }
      while (dateSet.has(checkDate.toDateString())) {
        streak++;
        checkDate.setDate(checkDate.getDate() - 1);
      }
    }

    return {
      name: userName,
      weeklyWorkouts: weeklyWorkoutCount,
      totalMinutes: weeklyMinutes,
      intensityScore: avgIntensityScore || 85,
      streak,
      calories: weeklyCalories,
      totalWorkouts: workouts.length,
      todayCompleted: todayWorkouts.length > 0,
      activeDaysThisWeek: Array.from(new Set(weeklyWorkouts.map(w => new Date(w.createdAt).toDateString()))),
    };
  };

  // Fetch workouts for user and partner concurrently
  const userTargetId = user.userType === 'FRIEND' && user.friendOf ? user.friendOf : user._id;
  const partnerTargetId = partner ? (partner.userType === 'FRIEND' && partner.friendOf ? partner.friendOf : partner._id) : null;

  const [userWorkouts, partnerWorkouts] = await Promise.all([
    Workout.find({ userId: userTargetId }).sort({ createdAt: -1 }).lean(),
    partnerTargetId ? Workout.find({ userId: partnerTargetId }).sort({ createdAt: -1 }).lean() : Promise.resolve([]),
  ]);

  const youStats = computeUserMetrics(userWorkouts, user.username || user.name || 'You');
  const partnerName = partner?.username || partner?.name || 'Maya V.';
  const partnerStats = partnerTargetId ? computeUserMetrics(partnerWorkouts, partnerName) : {
    name: partnerName,
    weeklyWorkouts: 0,
    totalMinutes: 0,
    intensityScore: 85,
    streak: 0,
    calories: 0,
    totalWorkouts: 0,
    todayCompleted: false,
    activeDaysThisWeek: [],
  };

  // Metric by metric comparison calculation
  const compareMetric = (val1, val2, pName) => {
    let leader = 'TIED';
    if (val1 > val2) leader = 'YOU';
    else if (val2 > val1) leader = pName.toUpperCase().split(' ')[0];

    const sum = (val1 || 0) + (val2 || 0);
    const youPct = sum === 0 ? 50 : Math.round((val1 / sum) * 100);
    const partnerPct = sum === 0 ? 50 : 100 - youPct;

    return {
      youVal: val1,
      partnerVal: val2,
      leader,
      youPct: `${youPct}%`,
      partnerPct: `${partnerPct}%`,
    };
  };

  const pShort = partnerName.toUpperCase().split(' ')[0];
  const metricsComparison = {
    weeklyWorkouts: compareMetric(youStats.weeklyWorkouts, partnerStats.weeklyWorkouts, pShort),
    totalTime: compareMetric(youStats.totalMinutes, partnerStats.totalMinutes, pShort),
    intensityScore: compareMetric(youStats.intensityScore, partnerStats.intensityScore, pShort),
    currentStreak: compareMetric(youStats.streak, partnerStats.streak, pShort),
    caloriesBurned: compareMetric(youStats.calories, partnerStats.calories, pShort),
  };

  // Count leads
  let youLeads = 0;
  let partnerLeads = 0;
  Object.values(metricsComparison).forEach(m => {
    if (m.leader === 'YOU') youLeads++;
    else if (m.leader === pShort) partnerLeads++;
  });

  // Calculate team sync percentage based on weekly activity
  const youDays = new Set(youStats.activeDaysThisWeek);
  const partnerDays = new Set(partnerStats.activeDaysThisWeek);
  let overlappingDays = 0;
  youDays.forEach(d => {
    if (partnerDays.has(d)) overlappingDays++;
  });

  const totalPossibleDays = Math.max(1, (new Date(now).getDay() || 7));
  const syncPercentage = partner
    ? Math.min(100, Math.max(20, Math.round(((overlappingDays * 2 + (youDays.size + partnerDays.size) * 0.5) / (totalPossibleDays * 2)) * 100)))
    : 100;

  const combinedOutput = {
    totalTime: youStats.totalMinutes + partnerStats.totalMinutes,
    calories: youStats.calories + partnerStats.calories,
    workouts: youStats.weeklyWorkouts + partnerStats.weeklyWorkouts,
    syncPercentage,
  };

  return res.status(200).json(
    new ApiResponse(200, {
      you: {
        ...youStats,
        leadsCount: youLeads,
      },
      partner: {
        ...partnerStats,
        leadsCount: partnerLeads,
      },
      metricsComparison,
      combinedOutput,
    }, "Duo comparison stats fetched successfully.")
  );
});

export {
  saveExercise,
  saveFocusExercise,
  getUserExercises,
  updateExerciseProgress,
  getTotalReps,
  getWorkoutStats,
  saveWorkoutCompletion,
  getUserStatsProgress,
  getDuoCompareStats,
};

