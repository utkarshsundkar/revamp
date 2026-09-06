import mongoose from "mongoose";
import request from "supertest";
import { app } from "../src/app.js";
import { User } from "../src/models/user.model.js";
import { PartnerRequest } from "../src/models/partnerRequest.model.js";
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

describe("POST /api/v2/users/send-partner-request", () => {
  it("should send a partner request successfully", async () => {
    const fromUser = await createUser({ username: "sender", email: "sender@test.com" });
    const toUser = await createUser({ username: "receiver", email: "receiver@test.com" });
    const token = generateToken(fromUser._id);

    const res = await request(app)
      .post("/api/v2/users/send-partner-request")
      .set("Authorization", `Bearer ${token}`)
      .send({ toUserId: toUser._id.toString() });

    expect(res.statusCode).toBe(200);
    expect(res.body.success).toBe(true);
    expect(res.body.data).toBeDefined();
    expect(res.body.data.fromUser).toBe(fromUser._id.toString());
    expect(res.body.data.toUser).toBe(toUser._id.toString());
    expect(res.body.data.status).toBe("pending");
  });

  it("should not allow sending request to self", async () => {
    const user = await createUser({ username: "self", email: "self@test.com" });
    const token = generateToken(user._id);

    const res = await request(app)
      .post("/api/v2/users/send-partner-request")
      .set("Authorization", `Bearer ${token}`)
      .send({ toUserId: user._id.toString() });

    expect(res.statusCode).toBe(400);
    expect(res.body.message).toBe("You cannot send a partner request to yourself");
  });

  it("should not allow duplicate pending requests", async () => {
    const fromUser = await createUser({ username: "dup_sender", email: "dupsender@test.com" });
    const toUser = await createUser({ username: "dup_receiver", email: "dupreceiver@test.com" });
    const token = generateToken(fromUser._id);

    await PartnerRequest.create({
      fromUser: fromUser._id,
      toUser: toUser._id,
      status: "pending",
    });

    const res = await request(app)
      .post("/api/v2/users/send-partner-request")
      .set("Authorization", `Bearer ${token}`)
      .send({ toUserId: toUser._id.toString() });

    expect(res.statusCode).toBe(400);
    expect(res.body.message).toBe("A partner request is already pending between you two");
  });
});

describe("POST /api/v2/users/accept-partner-request/:requestId", () => {
  it("should accept a partner request and link users", async () => {
    const userA = await createUser({ username: "userA", email: "userA@test.com" });
    const userB = await createUser({ username: "userB", email: "userB@test.com", userType: "FRIEND" });

    const requestDoc = await PartnerRequest.create({
      fromUser: userA._id,
      toUser: userB._id,
      status: "pending",
    });

    const tokenB = generateToken(userB._id);

    const res = await request(app)
      .post(`/api/v2/users/accept-partner-request/${requestDoc._id}`)
      .set("Authorization", `Bearer ${tokenB}`);

    expect(res.statusCode).toBe(200);
    expect(res.body.success).toBe(true);

    const updatedA = await User.findById(userA._id);
    const updatedB = await User.findById(userB._id);

    expect(updatedA.friendOf.toString()).toBe(userB._id.toString());
    expect(updatedB.friendOf.toString()).toBe(userA._id.toString());
  });

  it("should not accept someone else's request", async () => {
    const userA = await createUser({ username: "userA2", email: "userA2@test.com" });
    const userB = await createUser({ username: "userB2", email: "userB2@test.com" });
    const outsider = await createUser({ username: "outsider", email: "outsider@test.com" });

    const requestDoc = await PartnerRequest.create({
      fromUser: userA._id,
      toUser: userB._id,
      status: "pending",
    });

    const tokenOutsider = generateToken(outsider._id);

    const res = await request(app)
      .post(`/api/v2/users/accept-partner-request/${requestDoc._id}`)
      .set("Authorization", `Bearer ${tokenOutsider}`);

    expect(res.statusCode).toBe(401);
    expect(res.body.message).toBe("Invalid access token");
  });
});

describe("POST /api/v2/users/reject-partner-request/:requestId", () => {
  it("should reject a partner request", async () => {
    const userA = await createUser({ username: "userA3", email: "userA3@test.com" });
    const userB = await createUser({ username: "userB3", email: "userB3@test.com" });

    const requestDoc = await PartnerRequest.create({
      fromUser: userA._id,
      toUser: userB._id,
      status: "pending",
    });

    const tokenB = generateToken(userB._id);

    const res = await request(app)
      .post(`/api/v2/users/reject-partner-request/${requestDoc._id}`)
      .set("Authorization", `Bearer ${tokenB}`);

    expect(res.statusCode).toBe(200);
    expect(res.body.success).toBe(true);

    const updatedRequest = await PartnerRequest.findById(requestDoc._id);
    expect(updatedRequest.status).toBe("rejected");
  });
});

describe("POST /api/v2/users/unlink-partner", () => {
  it("should unlink partner successfully", async () => {
    const userA = await createUser({ username: "userA4", email: "userA4@test.com" });
    const userB = await createUser({ username: "userB4", email: "userB4@test.com" });

    userA.friendOf = userB._id;
    userB.friendOf = userA._id;
    await userA.save();
    await userB.save();

    const tokenA = generateToken(userA._id);

    const res = await request(app)
      .post("/api/v2/users/unlink-partner")
      .set("Authorization", `Bearer ${tokenA}`);

    expect(res.statusCode).toBe(200);
    expect(res.body.success).toBe(true);

    const updatedA = await User.findById(userA._id);
    const updatedB = await User.findById(userB._id);

    expect(updatedA.friendOf).toBeNull();
    expect(updatedB.friendOf).toBeNull();
  });

  it("should handle unlink when no partner exists", async () => {
    const user = await createUser({ username: "lonely", email: "lonely@test.com" });
    const token = generateToken(user._id);

    const res = await request(app)
      .post("/api/v2/users/unlink-partner")
      .set("Authorization", `Bearer ${token}`);

    expect(res.statusCode).toBe(200);
    expect(res.body.success).toBe(true);
  });
});
