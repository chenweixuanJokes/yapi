import { test, expect } from '@playwright/test';
import { attachConsoleErrors, expectNoFatalError } from '../support/assert-utils';

test.describe('L0 冒烟', () => {
  test('登录页渲染：输入框可见、无致命 JS 错误', async ({ page }) => {
    const errors = attachConsoleErrors(page);
    await page.goto('/login');
    await expect(page.locator('input[placeholder="Email"]')).toBeVisible({
      timeout: 20000,
    });
    await expect(page.locator('input[placeholder="Password"]')).toBeVisible();
    // 等待应用完全渲染（让迟到的 console 错误有机会冒出）
    await page.waitForTimeout(1500);
    expectNoFatalError(errors);
  });
});
