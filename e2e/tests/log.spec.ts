import { test, expect } from '@playwright/test';
import { uniq } from '../support/random';
import { login, firstGroupId, createProject } from '../support/api-seed';
import { attachConsoleErrors, expectNoFatalError } from '../support/assert-utils';

test.describe('操作动态（绿区）', () => {
  test('项目动态页渲染', async ({ page }) => {
    const errors = attachConsoleErrors(page);
    const token = await login();
    const gid = await firstGroupId(token);
    const pid = await createProject(token, gid, uniq('E2E动态项目'));

    await page.goto(`/project/${pid}/activity`);
    await page.waitForLoadState('domcontentloaded');
    // 等应用渲染，让迟到的 console 错误冒出
    await page.waitForTimeout(1500);
    expectNoFatalError(errors);
  });
});
