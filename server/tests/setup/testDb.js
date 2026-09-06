export const TEST_DB_URI = process.env.TEST_DB_URI || "";

export const connectTestDB = async () => {
  const { MongoMemoryServer } = await import("mongodb-memory-server");
  const mongod = await MongoMemoryServer.create();
  const uri = mongod.getUri();
  process.env.TEST_DB_URI = uri;
  await mongoose.connect(uri);
  return mongod;
};

export const closeTestDB = async (mongod) => {
  await mongoose.connection.close();
  if (mongod) {
    await mongod.stop();
  }
};

export const clearDB = async () => {
  const collections = mongoose.connection.collections;
  for (const key in collections) {
    await collections[key].deleteMany({});
  }
};
