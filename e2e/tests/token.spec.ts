import { test, expect } from '@playwright/test';
import { uniq, BASE } from '../support/random';
import { login, firstGroupId, createProject } from '../support/api-seed';
import { TokenPage } from '../pages/TokenPage';
import { attachConsoleErrors, expectNoFatalError } from '../support/assert-utils';

test.describe('项目 Token（黄区）', () => {
  test('查看 token 显示，且可 regenerate', async ({ page }) => {
    const errors = attachConsoleErrors(page);
    const token = await login();
    const gid = await firstGroupId(token);
    const pid = await createProject(token, gid, uniq('E2EToken项目'));

    // UI：token 配置页显示 token 字符串
    const tp = new TokenPage(page, String(pid));
    await tp.goto();
    await tp.openTokenTab();
    const t1 = await tp.getToken();
    expect(t1.length, 'token 应显示为非空字符串').toBeGreaterThan(0);

    // API：regenerate（对应 /api/project/update_token）生成新 token
    const reg = await fetch(`${BASE}/api/v1/projects/${pid}/token/regenerate`, {
      method: 'POST',
      headers: { Authorization: `Bearer ${token}` },
    });
    expect(reg.status, 'regenerate 应成功').toBeLessThan(300);
    const regBody = await reg.json().catch(() => null);
    const t2 = regBody?.token;
    expect(t2, 'regenerate 应返回新 token').toBeTruthy();
    expect(t2).not.toEqual(t1);

    expectNoFatalError(errors);
  });
});
