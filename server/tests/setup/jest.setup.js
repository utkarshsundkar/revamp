import mongoose from "mongoose";
import { connectTestDB, closeTestDB, clearDB } from "./testDb.js";

let mongod;

beforeAll(async () => {
  mongod = await connectTestDB();
});

afterAll(async () => {
  await closeTestDB(mongod);
});

beforeEach(async () => {
  await clearDB();
});
