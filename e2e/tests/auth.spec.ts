import { test, expect } from '@playwright/test';
import { LoginPage } from '../pages/LoginPage';
import { ADMIN } from '../support/random';
import {
  attachConsoleErrors,
  expectNoFatalError,
  expectToastSuccess,
} from '../support/assert-utils';

test.describe('认证流程', () => {
  test('admin 登录成功，跳转 /group 并提示成功', async ({ page }) => {
    const errors = attachConsoleErrors(page);
    const login = new LoginPage(page);
    await login.goto();
    await login.login(ADMIN.email, ADMIN.password);

    await expect(page).toHaveURL(/\/group/, { timeout: 15000 });
    await expectToastSuccess(page, '登录成功');
    expectNoFatalError(errors);
  });

  test('错误密码登录失败，不跳转 /group', async ({ page }) => {
    const login = new LoginPage(page);
    await login.goto();
    await login.login(ADMIN.email, 'wrong-password-xxx');

    // 等待可能的请求与 toast 处理后，确认仍在登录页
    await page.waitForTimeout(2500);
    await expect(page).not.toHaveURL(/\/group/);
  });
});
