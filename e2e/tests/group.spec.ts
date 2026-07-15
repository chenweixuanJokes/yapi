import { test, expect } from '@playwright/test';
import { GroupPage } from '../pages/GroupPage';
import { attachConsoleErrors, expectNoFatalError } from '../support/assert-utils';

test.describe('分组（绿区）', () => {
  test('查看分组列表与项目列表 Tab', async ({ page }) => {
    const errors = attachConsoleErrors(page);
    const group = new GroupPage(page);
    await group.goto();
    await expect(page.locator('.group-list')).toBeVisible({ timeout: 10000 });
    await group.expectProjectListTab();
    expectNoFatalError(errors);
  });
});
