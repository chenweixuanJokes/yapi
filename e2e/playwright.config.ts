import { defineConfig, devices } from '@playwright/test';

const BASE = process.env.E2E_BASE_URL || 'http://localhost:3000';
const JAVA_HOME =
  process.env.JAVA_HOME ||
  '/Users/chenwx57/Library/Java/JavaVirtualMachines/temurin-25.0.3/Contents/Home';

export default defineConfig({
  testDir: './tests',
  // 共享单一 Java 后端 + 随机化不清库策略：串行避免数据竞争
  fullyParallel: false,
  workers: 1,
  retries: process.env.CI ? 1 : 0,
  forbidOnly: !!process.env.CI,
  reporter: [['html', { open: 'never' }], ['list']],

  use: {
    baseURL: BASE,
    trace: 'on-first-retry',
    video: 'retain-on-failure',
    screenshot: 'only-on-failure',
    actionTimeout: 15_000,
    navigationTimeout: 30_000,
    ignoreHTTPSErrors: true,
  },

  webServer: {
    command: 'bash e2e/support/start-env.sh',
    url: BASE,
    timeout: 240_000, // build 前端 + 起 jar 首次较慢
    reuseExistingServer: !process.env.CI,
    env: {
      JAVA_HOME,
      YAPI_ADMIN_ACCOUNT: 'admin@admin.com',
      YAPI_ADMIN_PASSWORD: 'ymfe.org',
    },
  },

  // globalSetup 在 webServer 就绪后、所有 project 前运行：登录 admin + 注册 tester + 写 storageState
  globalSetup: './global-setup',

  projects: [
    {
      // 未登录套件：登录页冒烟 + 登录流程本身（需从未登录态开始）
      name: 'anonymous',
      testMatch: /smoke\.spec\.ts|auth\.spec\.ts/,
      use: { ...devices['Desktop Chrome'] },
    },
    {
      // 已登录套件：其余业务用例复用 admin 登录态
      name: 'authenticated',
      testIgnore: /smoke\.spec\.ts|auth\.spec\.ts/,
      use: {
        ...devices['Desktop Chrome'],
        storageState: 'e2e/.auth/admin.json',
      },
    },
  ],
});
