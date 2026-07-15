import { test, expect } from '@playwright/test';
import { uniq } from '../support/random';
import {
  login,
  firstGroupId,
  createProject,
  followProject,
  unfollowProject,
} from '../support/api-seed';
import { attachConsoleErrors, expectNoFatalError } from '../support/assert-utils';

test.describe('关注（绿区）', () => {
  test('已关注项目出现在关注列表，取消后消失', async ({ page }) => {
    const errors = attachConsoleErrors(page);

    const token = await login();
    const gid = await firstGroupId(token);
    const projName = uniq('E2E关注项目');
    const pid = await createProject(token, gid, projName);

    // API 关注 → 关注列表应显示该项目
    await followProject(token, pid);
    await page.goto('/follow');
    await expect(page.getByText(projName).first()).toBeVisible({ timeout: 10000 });

    // API 取消关注 → 关注列表应不再显示
    await unfollowProject(token, pid);
    await page.goto('/follow');
    await expect(page.getByText(projName)).toHaveCount(0);

    expectNoFatalError(errors);
  });
});
