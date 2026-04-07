import { defineConfig, devices } from '@playwright/test'

/**
 * E2E：需后端 http://127.0.0.1:9092（与 Vite proxy、application.yml 一致）。
 * 本地：终端 A `mvn -q spring-boot:run`（backend），终端 B `npm run dev`（frontend），再 `npm run test:e2e`。
 * CI：可设 CI=1 并同时拉起服务，或仅跑白盒/单元而将 E2E 标为可选。
 */
export default defineConfig({
  testDir: './e2e',
  fullyParallel: true,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 1 : 0,
  workers: 1,
  reporter: [['list']],
  use: {
    baseURL: 'http://127.0.0.1:5173',
    trace: 'on-first-retry',
    screenshot: 'only-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
  webServer: {
    command: 'npm run dev -- --host 127.0.0.1 --port 5173',
    url: 'http://127.0.0.1:5173',
    reuseExistingServer: !process.env.CI,
    timeout: 90_000,
  },
})
