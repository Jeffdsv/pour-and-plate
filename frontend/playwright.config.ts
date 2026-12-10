import { defineConfig, devices } from '@playwright/test'

// browser tests for the frontend, the api is faked in each test so no backend or database is needed
export default defineConfig({
  testDir: './e2e',
  // fail the run on ci if a test was left with test.only by mistake
  forbidOnly: !!process.env.CI,
  // one retry on ci, a slow machine can make a test flaky
  retries: process.env.CI ? 1 : 0,
  reporter: process.env.CI ? 'github' : 'list',
  use: {
    baseURL: 'http://localhost:5173',
    // keeps a trace of the first retry so a failure on ci can be replayed
    trace: 'on-first-retry',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
  // starts the vite dev server before the tests, or reuses it if it already runs
  webServer: {
    command: 'npm run dev',
    url: 'http://localhost:5173',
    reuseExistingServer: !process.env.CI,
  },
})