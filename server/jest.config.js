export default {
  testEnvironment: "node",
  transform: {},
  moduleFileExtensions: ["js", "mjs", "json"],
  testMatch: ["**/tests/**/*.test.js"],
  setupFilesAfterSetup: ["<rootDir>/tests/setup/jest.setup.js"],
  testTimeout: 30000,
  forceExit: true,
  detectOpenHandles: true,
  injectGlobals: true,
  fakeTimers: {
    enableGlobally: true,
  },
};
