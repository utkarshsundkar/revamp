import mongoose from "mongoose";
import request from "supertest";
import { app } from "../src/app.js";
import { User } from "../src/models/user.model.js";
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

describe("GET /api/v2/xp/:userId", () => {
  it("should return 400 if userId is missing", async () => {
    const res = await request(app).get("/api/v2/xp/");
    expect(res.statusCode).toBe(404);
  });

  it("should create and return XP profile for new user", async () => {
    const user = await createUser({ username: "xp_user", email: "xp@test.com" });
    const token = generateToken(user._id);

    const res = await request(app)
      .get(`/api/v2/xp/${user._id}`)
      .set("Authorization", `Bearer ${token}`);

    expect(res.statusCode).toBe(200);
    expect(res.body.data).toBeDefined();
    expect(res.body.data.totalXP).toBe(0);
    expect(res.body.data.level).toBe(1);
    expect(res.body.data.rank).toBe("IRON");
  });

  it("should return existing XP profile", async () => {
    const user = await createUser({ username: "xp_user2", email: "xp2@test.com" });
    await createXP(user._id, { totalXP: 1500, level: 5, rank: "SILVER", weeklyXP: 200, monthlyXP: 500 });
    const token = generateToken(user._id);

    const res = await request(app)
      .get(`/api/v2/xp/${user._id}`)
      .set("Authorization", `Bearer ${token}`);

    expect(res.statusCode).toBe(200);
    expect(res.body.data.totalXP).toBe(1500);
    expect(res.body.data.level).toBe(5);
    expect(res.body.data.rank).toBe("SILVER");
    expect(res.body.data.weeklyXP).toBe(200);
    expect(res.body.data.monthlyXP).toBe(500);
  });

  it("should include levelInfo in response", async () => {
    const user = await createUser({ username: "xp_user3", email: "xp3@test.com" });
    await createXP(user._id, { totalXP: 2500 });
    const token = generateToken(user._id);

    const res = await request(app)
      .get(`/api/v2/xp/${user._id}`)
      .set("Authorization", `Bearer ${token}`);

    expect(res.statusCode).toBe(200);
    expect(res.body.data.levelInfo).toBeDefined();
    expect(res.body.data.levelInfo.level).toBeDefined();
    expect(res.body.data.levelInfo.rank).toBeDefined();
    expect(res.body.data.levelInfo.progressPct).toBeDefined();
  });
});

describe("GET /api/v2/xp/duo/:userId", () => {
  it("should return 400 if userId is missing", async () => {
    const res = await request(app).get("/api/v2/xp/duo/");
    expect(res.statusCode).toBe(400);
    expect(res.body.message).toBe("userId is required");
  });

  it("should return 404 if user not found", async () => {
    const fakeId = new mongoose.Types.ObjectId().toString();
    const res = await request(app).get(`/api/v2/xp/duo/${fakeId}`);
    expect(res.statusCode).toBe(404);
    expect(res.body.message).toBe("User not found");
  });

  it("should return duo XP for user without partner", async () => {
    const user = await createUser({ username: "solo_xp", email: "soloxp@test.com" });
    await createXP(user._id, { totalXP: 3000, level: 7, rank: "GOLD" });
    const token = generateToken(user._id);

    const res = await request(app)
      .get(`/api/v2/xp/duo/${user._id}`)
      .set("Authorization", `Bearer ${token}`);

    expect(res.statusCode).toBe(200);
    expect(res.body.data).toBeDefined();
    expect(res.body.data.duoXP).toBe(3000);
    expect(res.body.data.duoLevel).toBe(7);
    expect(res.body.data.duoRank).toBe("GOLD");
    expect(res.body.data.you).toBeDefined();
    expect(res.body.data.partner).toBeNull();
  });

  it("should return combined duo XP for user with partner", async () => {
    const user = await createUser({ username: "alice_xp", email: "alicexp@test.com" });
    const partner = await createUser({ username: "bob_xp", email: "bobxp@test.com", userType: "FRIEND", friendOf: user._id });
    user.friendOf = partner._id;
    await user.save();

    await createXP(user._id, { totalXP: 2000, level: 5, rank: "SILVER" });
    await createXP(partner._id, { totalXP: 3500, level: 7, rank: "GOLD" });

    const token = generateToken(user._id);

    const res = await request(app)
      .get(`/api/v2/xp/duo/${user._id}`)
      .set("Authorization", `Bearer ${token}`);

    expect(res.statusCode).toBe(200);
    expect(res.body.data.duoXP).toBe(5500);
    expect(res.body.data.duoLevelInfo).toBeDefined();
    expect(res.body.data.you.totalXP).toBe(2000);
    expect(res.body.data.partner.totalXP).toBe(3500);
  });

  it("should handle FRIEND user type correctly", async () => {
    const normalUser = await createUser({ username: "normal_xp", email: "normalxp@test.com" });
    const friendUser = await createUser({ username: "friend_xp", email: "friendxp@test.com", userType: "FRIEND", friendOf: normalUser._id });
    normalUser.friendOf = friendUser._id;
    await normalUser.save();

    await createXP(normalUser._id, { totalXP: 1000, level: 4, rank: "BRONZE" });
    await createXP(friendUser._id, { totalXP: 5000, level: 9, rank: "PLATINUM" });

    const token = generateToken(friendUser._id);

    const res = await request(app)
      .get(`/api/v2/xp/duo/${friendUser._id}`)
      .set("Authorization", `Bearer ${token}`);

    expect(res.statusCode).toBe(200);
    expect(res.body.data.you.userId).toBe(normalUser._id.toString());
    expect(res.body.data.partner.userId).toBe(friendUser._id.toString());
    expect(res.body.data.duoXP).toBe(6000);
  });
});
