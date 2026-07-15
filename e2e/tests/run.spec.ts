import { test, expect } from '@playwright/test';
import { uniq } from '../support/random';
import { login, firstGroupId, createProject, createCat, createInterface } from '../support/api-seed';
import { RunPage } from '../pages/RunPage';
import { RUN_STUB } from '../support/run-stub';
import { attachConsoleErrors, expectNoFatalError } from '../support/assert-utils';

test.describe('接口运行（红区 P3-4，mock crossRequest）', () => {
  test('运行接口→响应渲染→状态 200', async ({ page }) => {
    const errors = attachConsoleErrors(page);
    // 注入 mock crossRequest（须在页面加载前）
    await page.addInitScript(RUN_STUB);

    const token = await login();
    const gid = await firstGroupId(token);
    const pid = await createProject(token, gid, uniq('E2E运行项目'));
    const catid = await createCat(token, pid, uniq('E2E运行分类'));
    const ifaceId = await createInterface(token, pid, catid, {
      title: '运行接口', method: 'GET', path: '/run-test',
    });

    const run = new RunPage(page);
    await run.goto(String(pid), String(ifaceId));
    await run.send();
    await run.waitForResponse();

    const status = await run.resStatusText();
    expect(status, `响应状态应含 200: ${status}`).toContain('200');
    expectNoFatalError(errors);
  });
});
