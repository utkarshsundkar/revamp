import XP, {
  XP_ACTIONS,
  getLevelFromXP,
  getExerciseLevelFromXP,
  getProfileLevelFromXP,
  getXpPerRepForExercise
} from '../models/xp.model.js';
import { User } from '../models/user.model.js';
import Workout from '../models/workout.model.js';
import Exercise from '../models/exercise.model.js';
import { ApiError } from '../utils/ApiError.js';
import { ApiResponse } from '../utils/ApiResponse.js';
import { asyncHandler } from '../utils/asyncHandler.js';
import mongoose from 'mongoose';

// ─── Helper: get or create XP profile ────────────────────────────────────────
const getOrCreateXPProfile = async (userId) => {
  let xpProfile = await XP.findOne({ userId });
  if (!xpProfile) {
    xpProfile = await XP.create({ userId });
  }
  return xpProfile;
};

// ─── Helper: Sync/Backfill XP from existing Exercise collection ───────────────
export const syncUserXPFromHistory = async (userId) => {
  let xpProfile = await getOrCreateXPProfile(userId);

  const [exercises, workouts] = await Promise.all([
    Exercise.find({ userId }),
    Workout.find({ userId }),
  ]);

  const exerciseMap = {};

  if (exercises && exercises.length > 0) {
    for (const ex of exercises) {
      const name = ex.exercise_name || '';
      const normName = name.toLowerCase().trim();
      if (!normName) continue;

      if (!exerciseMap[normName]) {
        exerciseMap[normName] = {
          exerciseName: name,
          totalReps: 0,
          totalXP: 0,
          level: 1,
        };
      }
      const reps = ex.reps_performed || 0;
      exerciseMap[normName].totalReps += reps;
      const perRepXP = getXpPerRepForExercise(name);
      exerciseMap[normName].totalXP += reps * perRepXP;
      exerciseMap[normName].level = getExerciseLevelFromXP(exerciseMap[normName].totalXP);
    }
  }

  if (workouts && workouts.length > 0) {
    for (const w of workouts) {
      const name = w.workout_name || '';
      const normName = name.toLowerCase().trim();
      if (!normName) continue;

      if (!exerciseMap[normName]) {
        exerciseMap[normName] = {
          exerciseName: name,
          totalReps: 0,
          totalXP: 0,
          level: 1,
        };
      }
      const reps = w.total_exercises || 10;
      exerciseMap[normName].totalReps += reps;
      const perRepXP = getXpPerRepForExercise(name);
      exerciseMap[normName].totalXP += reps * perRepXP;
      exerciseMap[normName].level = getExerciseLevelFromXP(exerciseMap[normName].totalXP);
    }
  }

  const updatedExerciseList = Object.values(exerciseMap);
  const aggregatedXP = updatedExerciseList.reduce((sum, item) => sum + item.totalXP, 0);

  if (aggregatedXP > xpProfile.totalXP) {
    xpProfile.totalXP = aggregatedXP;
    xpProfile.level = getProfileLevelFromXP(aggregatedXP);
    const levelInfo = getLevelFromXP(aggregatedXP);
    xpProfile.rank = levelInfo.rank;
  }

  for (const item of updatedExerciseList) {
    const existingIndex = (xpProfile.exerciseXP || []).findIndex(
      e => e.exerciseName.toLowerCase().trim() === item.exerciseName.toLowerCase().trim()
    );
    if (existingIndex >= 0) {
      if (item.totalXP > xpProfile.exerciseXP[existingIndex].totalXP) {
        xpProfile.exerciseXP[existingIndex].totalReps = item.totalReps;
        xpProfile.exerciseXP[existingIndex].totalXP = item.totalXP;
        xpProfile.exerciseXP[existingIndex].level = item.level;
      }
    } else {
      xpProfile.exerciseXP.push(item);
    }
  }

  xpProfile.markModified('exerciseXP');
  await xpProfile.save();
  return xpProfile;
};

// ─── Helper: reset weekly/monthly XP buckets if stale ────────────────────────
const resetStaleBuckets = (xpProfile) => {
  const now = new Date();

  const dayOfWeek = now.getDay();
  const diffToMonday = dayOfWeek === 0 ? 6 : dayOfWeek - 1;
  const startOfThisWeek = new Date(now);
  startOfThisWeek.setDate(now.getDate() - diffToMonday);
  startOfThisWeek.setHours(0, 0, 0, 0);

  if (!xpProfile.weeklyXPResetAt || xpProfile.weeklyXPResetAt < startOfThisWeek) {
    xpProfile.weeklyXP = 0;
    xpProfile.weeklyXPResetAt = now;
    xpProfile.weeklyGoalAwardedAt = null;
  }

  const startOfThisMonth = new Date(now.getFullYear(), now.getMonth(), 1);
  if (!xpProfile.monthlyXPResetAt || xpProfile.monthlyXPResetAt < startOfThisMonth) {
    xpProfile.monthlyXP = 0;
    xpProfile.monthlyXPResetAt = now;
    xpProfile.monthlyGoalAwardedAt = null;
  }

  return xpProfile;
};

// ─── CORE ENGINE: Award XP ────────────────────────────────────────────────────
export const awardXP = async (userId, action, meta = {}) => {
  const actionDef = XP_ACTIONS[action];
  if (!actionDef && !meta.xpOverride) {
    console.warn(`[XP] Unknown action: ${action}`);
    return null;
  }

  const xpToAdd = meta.xpOverride ?? (actionDef ? actionDef.xp : 0);
  const note = meta.note || (actionDef ? actionDef.label : 'XP Awarded');

  let xpProfile = await getOrCreateXPProfile(userId);
  xpProfile = resetStaleBuckets(xpProfile);

  xpProfile.totalXP += xpToAdd;
  xpProfile.weeklyXP += xpToAdd;
  xpProfile.monthlyXP += xpToAdd;

  const levelInfo = getLevelFromXP(xpProfile.totalXP);
  xpProfile.level = levelInfo.level;
  xpProfile.rank = levelInfo.rank;

  if (action === 'WORKOUT_COMPLETE' || action === 'FIRST_WORKOUT_TODAY') {
    xpProfile.lastWorkoutDate = new Date();
  }

  xpProfile.xpLogs.push({
    action,
    xpAwarded: xpToAdd,
    note,
    workoutId: meta.workoutId ? new mongoose.Types.ObjectId(meta.workoutId) : null,
  });

  await xpProfile.save();
  return {
    xpAwarded: xpToAdd,
    totalXP: xpProfile.totalXP,
    level: xpProfile.level,
    rank: xpProfile.rank,
    levelInfo,
  };
};

// ─── CONTROLLER: Award XP Manually ──────────────────────────────────────────
const awardXPHandler = asyncHandler(async (req, res) => {
  const { userId, action, note, workoutId } = req.body;

  if (!userId || !action) {
    throw new ApiError(400, 'userId and action are required');
  }

  const result = await awardXP(userId, action, { note, workoutId });

  return res.status(200).json(
    new ApiResponse(200, result, `XP awarded successfully for action: ${action}`)
  );
});

// ─── CONTROLLER: Update Specific Exercise XP ────────────────────────────────
const updateExerciseXPHandler = asyncHandler(async (req, res) => {
  const { userId, exerciseName, repsPerformed = 0, xpEarned: reqXpEarned } = req.body;

  if (!userId || !exerciseName) {
    throw new ApiError(400, 'userId and exerciseName are required');
  }

  let xpProfile = await getOrCreateXPProfile(userId);
  const normName = exerciseName.toLowerCase().trim();
  const perRepXP = getXpPerRepForExercise(exerciseName);
  const earnedXP = reqXpEarned ?? Math.max(0, repsPerformed * perRepXP);

  let exItem = (xpProfile.exerciseXP || []).find(
    e => e.exerciseName.toLowerCase().trim() === normName
  );

  if (!exItem) {
    const newEx = {
      exerciseName,
      totalReps: repsPerformed,
      totalXP: earnedXP,
      level: getExerciseLevelFromXP(earnedXP),
    };
    xpProfile.exerciseXP.push(newEx);
    exItem = newEx;
  } else {
    exItem.totalReps += repsPerformed;
    exItem.totalXP += earnedXP;
    exItem.level = getExerciseLevelFromXP(exItem.totalXP);
  }

  xpProfile.totalXP += earnedXP;
  xpProfile.weeklyXP += earnedXP;
  xpProfile.monthlyXP += earnedXP;
  xpProfile.level = getProfileLevelFromXP(xpProfile.totalXP);
  const levelInfo = getLevelFromXP(xpProfile.totalXP);
  xpProfile.rank = levelInfo.rank;

  xpProfile.xpLogs.push({
    action: 'EXERCISE_PERFORMED',
    xpAwarded: earnedXP,
    note: `${exerciseName}: +${earnedXP} XP (${repsPerformed} reps)`,
  });

  xpProfile.markModified('exerciseXP');
  await xpProfile.save();

  return res.status(200).json(
    new ApiResponse(200, {
      userId,
      exerciseName,
      exerciseTotalXP: exItem.totalXP,
      exerciseLevel: exItem.level,
      profileTotalXP: xpProfile.totalXP,
      profileLevel: xpProfile.level,
      levelInfo,
      exerciseXP: xpProfile.exerciseXP,
    }, 'Exercise XP updated successfully in MongoDB')
  );
});

// ─── CONTROLLER: Get User XP Profile ─────────────────────────────────────────
const getUserXP = asyncHandler(async (req, res) => {
  const { userId } = req.params;

  if (!userId) throw new ApiError(400, 'userId is required');

  let xpProfile = await syncUserXPFromHistory(userId);
  xpProfile = resetStaleBuckets(xpProfile);
  await xpProfile.save();

  const levelInfo = getLevelFromXP(xpProfile.totalXP);

  const exerciseXPMap = {};
  (xpProfile.exerciseXP || []).forEach(e => {
    exerciseXPMap[e.exerciseName.toLowerCase().trim()] = {
      exerciseName: e.exerciseName,
      totalReps: e.totalReps,
      totalXP: e.totalXP,
      level: e.level,
    };
  });

  const recentLogs = [...xpProfile.xpLogs]
    .sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt))
    .slice(0, 20);

  return res.status(200).json(
    new ApiResponse(200, {
      userId,
      totalXP: xpProfile.totalXP,
      weeklyXP: xpProfile.weeklyXP,
      monthlyXP: xpProfile.monthlyXP,
      level: xpProfile.level,
      rank: xpProfile.rank,
      levelInfo,
      exerciseXP: xpProfile.exerciseXP,
      exerciseXPMap,
      recentLogs,
      lastWorkoutDate: xpProfile.lastWorkoutDate,
    }, 'XP profile fetched successfully')
  );
});

// ─── CONTROLLER: Get DUO XP Bank ─────────────────────────────────────────────
const getDuoXP = asyncHandler(async (req, res) => {
  const { userId } = req.params;

  if (!userId) throw new ApiError(400, 'userId is required');

  const user = await User.findById(userId);
  if (!user) throw new ApiError(404, 'User not found');

  let normalUserId = userId;
  let partnerUserId = null;

  if (user.userType === 'FRIEND' && user.friendOf) {
    normalUserId = user.friendOf.toString();
    partnerUserId = userId;
  } else {
    const partner = await User.findOne({ friendOf: user._id, userType: 'FRIEND' });
    if (partner) {
      partnerUserId = partner._id.toString();
    }
  }

  const [normalXP, partnerXP] = await Promise.all([
    getOrCreateXPProfile(normalUserId),
    partnerUserId ? getOrCreateXPProfile(partnerUserId) : null,
  ]);

  const [normalUser, partnerUser] = await Promise.all([
    User.findById(normalUserId).select('username'),
    partnerUserId ? User.findById(partnerUserId).select('username') : null,
  ]);

  const normalLevelInfo = getLevelFromXP(normalXP.totalXP);
  const partnerLevelInfo = partnerXP ? getLevelFromXP(partnerXP.totalXP) : null;
  const duoTotalXP = normalXP.totalXP + (partnerXP?.totalXP || 0);
  const duoLevelInfo = getLevelFromXP(duoTotalXP);

  return res.status(200).json(
    new ApiResponse(200, {
      duoXP: duoTotalXP,
      duoLevel: duoLevelInfo.level,
      duoRank: duoLevelInfo.rank,
      duoLevelInfo,
      you: {
        userId: normalUserId,
        username: normalUser?.username || 'You',
        totalXP: normalXP.totalXP,
        level: normalLevelInfo.level,
        rank: normalLevelInfo.rank,
      },
      partner: partnerXP ? {
        userId: partnerUserId,
        username: partnerUser?.username || 'Partner',
        totalXP: partnerXP.totalXP,
        level: partnerLevelInfo.level,
        rank: partnerLevelInfo.rank,
      } : null,
    }, 'DUO XP bank fetched successfully')
  );
});

// ─── CONTROLLER: XP Leaderboard ───────────────────────────────────────────────
const getXPLeaderboard = asyncHandler(async (req, res) => {
  const { limit = 10 } = req.query;

  const topProfiles = await XP.find({})
    .sort({ totalXP: -1 })
    .limit(Number(limit))
    .populate('userId', 'username');

  const leaderboard = topProfiles.map((profile, index) => {
    const levelInfo = getLevelFromXP(profile.totalXP);
    return {
      rank: index + 1,
      userId: profile.userId?._id,
      username: profile.userId?.username || 'Unknown',
      totalXP: profile.totalXP,
      level: profile.level,
      levelRank: profile.rank,
      levelInfo,
    };
  });

  return res.status(200).json(
    new ApiResponse(200, leaderboard, 'XP leaderboard fetched successfully')
  );
});

export { awardXPHandler, updateExerciseXPHandler, getUserXP, getDuoXP, getXPLeaderboard };

