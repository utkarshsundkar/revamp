import mongoose from "mongoose";
import request from "supertest";
import { app } from "../src/app.js";
import { User } from "../src/models/user.model.js";
import { Workout } from "../src/models/workout.model.js";
import { XP } from "../src/models/xp.model.js";
import jwt from "jsonwebtoken";

const generateToken = (userId) => {
  return jwt.sign({ _id: userId }, process.env.ACCESS_TOKEN_SECRET || "testsecret", {
    expiresIn: "1h",
  });
};

const createUser = async (overrides = {}) => {
  const user = await User.create({
    username: overrides.username || "testuser",
    email: overrides.email || "test@example.com",
    userType: overrides.userType || "NORMAL",
    friendOf: overrides.friendOf || null,
    ...overrides,
  });
  return user;
};

const createWorkout = async (userId, overrides = {}) => {
  const workout = await Workout.create({
    userId,
    workout_name: overrides.workout_name || "Test Workout",
    duration_seconds: overrides.duration_seconds || 1200,
    calories_burned: overrides.calories_burned || 300,
    intensity_score: overrides.intensity_score || 80,
    total_exercises: overrides.total_exercises || 5,
    perfect_exercises: overrides.perfect_exercises || 3,
    is_perfect: overrides.is_perfect || false,
    origin: overrides.origin || "home",
    createdAt: overrides.createdAt || new Date(),
    ...overrides,
  });
  return workout;
};

const createXP = async (userId, overrides = {}) => {
  const xp = await XP.create({
    userId,
    totalXP: overrides.totalXP || 0,
    level: overrides.level || 1,
    rank: overrides.rank || "IRON",
    weeklyXP: overrides.weeklyXP || 0,
    monthlyXP: overrides.monthlyXP || 0,
    ...overrides,
  });
  return xp;
};

describe("GET /api/v2/exercise/duo-compare", () => {
  it("should return 400 if userId is missing", async () => {
    const res = await request(app).get("/api/v2/exercise/duo-compare");
    expect(res.statusCode).toBe(400);
    expect(res.body.message).toBe("userId is required");
  });

  it("should return 404 if user not found", async () => {
    const fakeId = new mongoose.Types.ObjectId().toString();
    const res = await request(app)
      .get(`/api/v2/exercise/duo-compare?userId=${fakeId}`);
    expect(res.statusCode).toBe(404);
    expect(res.body.message).toBe("User not found");
  });

  it("should return stats with no partner when user has no friendOf", async () => {
    const user = await createUser({ username: "solo_user", email: "solo@test.com" });
    const token = generateToken(user._id);

    const res = await request(app)
      .get(`/api/v2/exercise/duo-compare?userId=${user._id}`)
      .set("Authorization", `Bearer ${token}`);

    expect(res.statusCode).toBe(200);
    expect(res.body.data).toBeDefined();
    expect(res.body.data.you).toBeDefined();
    expect(res.body.data.partner).toBeDefined();
    expect(res.body.data.metricsComparison).toBeDefined();
    expect(res.body.data.combinedOutput).toBeDefined();
    expect(res.body.data.partner.weeklyWorkouts).toBe(0);
  });

  it("should compare two users with workouts", async () => {
    const user = await createUser({ username: "alice", email: "alice@test.com" });
    const partner = await createUser({ username: "bob", email: "bob@test.com", userType: "FRIEND", friendOf: user._id });
    
    // Link them bidirectionally
    user.friendOf = partner._id;
    await user.save();

    const token = generateToken(user._id);

    // Create workouts for both users this week
    const now = new Date();
    const monday = new Date(now);
    monday.setDate(now.getDate() - ((now.getDay() + 6) % 7));
    monday.setHours(0, 0, 0, 0);

    await createWorkout(user._id, { createdAt: new Date(monday.getTime() + 86400000) });
    await createWorkout(partner._id, { createdAt: new Date(monday.getTime() + 86400000 * 2) });

    const res = await request(app)
      .get(`/api/v2/exercise/duo-compare?userId=${user._id}&partnerId=${partner._id}`)
      .set("Authorization", `Bearer ${token}`);

    expect(res.statusCode).toBe(200);
    expect(res.body.data.you.weeklyWorkouts).toBe(1);
    expect(res.body.data.partner.weeklyWorkouts).toBe(1);
    expect(res.body.data.metricsComparison).toHaveProperty("weeklyWorkouts");
    expect(res.body.data.metricsComparison).toHaveProperty("totalTime");
    expect(res.body.data.metricsComparison).toHaveProperty("intensityScore");
    expect(res.body.data.metricsComparison).toHaveProperty("currentStreak");
    expect(res.body.data.metricsComparison).toHaveProperty("caloriesBurned");
  });

  it("should resolve partner from user.friendOf when partnerId not provided", async () => {
    const partner = await createUser({ username: "charlie", email: "charlie@test.com", userType: "FRIEND" });
    const user = await createUser({ username: "dave", email: "dave@test.com", friendOf: partner._id });
    
    const token = generateToken(user._id);

    await createWorkout(user._id);
    await createWorkout(partner._id);

    const res = await request(app)
      .get(`/api/v2/exercise/duo-compare?userId=${user._id}`)
      .set("Authorization", `Bearer ${token}`);

    expect(res.statusCode).toBe(200);
    expect(res.body.data.you).toBeDefined();
    expect(res.body.data.partner).toBeDefined();
  });

  it("should calculate sync percentage correctly", async () => {
    const user = await createUser({ username: "eve", email: "eve@test.com" });
    const partner = await createUser({ username: "frank", email: "frank@test.com", userType: "FRIEND", friendOf: user._id });
    user.friendOf = partner._id;
    await user.save();

    const token = generateToken(user._id);
    const monday = new Date();
    monday.setDate(monday.getDate() - ((monday.getDay() + 6) % 7));
    monday.setHours(0, 0, 0, 0);

    // Both work out on the same day
    await createWorkout(user._id, { createdAt: new Date(monday.getTime() + 86400000) });
    await createWorkout(partner._id, { createdAt: new Date(monday.getTime() + 86400000) });

    const res = await request(app)
      .get(`/api/v2/exercise/duo-compare?userId=${user._id}`)
      .set("Authorization", `Bearer ${token}`);

    expect(res.statusCode).toBe(200);
    expect(res.body.data.combinedOutput.syncPercentage).toBeGreaterThanOrEqual(20);
    expect(res.body.data.combinedOutput.syncPercentage).toBeLessThanOrEqual(100);
  });

  it("should handle user with FRIEND type correctly", async () => {
    const normalUser = await createUser({ username: "grace", email: "grace@test.com" });
    const friendUser = await createUser({ username: "henry", email: "henry@test.com", userType: "FRIEND", friendOf: normalUser._id });
    normalUser.friendOf = friendUser._id;
    await normalUser.save();

    const token = generateToken(friendUser._id);

    await createWorkout(normalUser._id);
    await createWorkout(friendUser._id);

    const res = await request(app)
      .get(`/api/v2/exercise/duo-compare?userId=${friendUser._id}`)
      .set("Authorization", `Bearer ${token}`);

    expect(res.statusCode).toBe(200);
    expect(res.body.data.you).toBeDefined();
    expect(res.body.data.partner).toBeDefined();
  });
});
