import express from 'express';
import { awardXPHandler, updateExerciseXPHandler, getUserXP, getDuoXP, getXPLeaderboard } from '../controllers/xp.controller.js';

const router = express.Router();

// Award XP manually (challenge win, admin, etc.)
router.post('/award', awardXPHandler);

// Update/record exercise-specific XP & reps
router.post('/update-exercise', updateExerciseXPHandler);

// Get a user's full XP profile (including per-exercise XP and level breakdown)
router.get('/:userId', getUserXP);

// Get DUO XP bank (user + partner combined)
router.get('/duo/:userId', getDuoXP);

// XP Leaderboard (top N users by XP)
router.get('/leaderboard/top', getXPLeaderboard);

export default router;

