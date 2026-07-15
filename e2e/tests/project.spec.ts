import { test, expect } from '@playwright/test';
import { uniq, BASE } from '../support/random';
import { login } from '../support/api-seed';
import { AddProjectPage } from '../pages/ProjectPage';
import { attachConsoleErrors, expectNoFatalError } from '../support/assert-utils';

test.describe('项目管理（绿区）', () => {
  test('新建项目→跳转接口列表页→删除项目（CRUD 闭环）', async ({ page }) => {
    const errors = attachConsoleErrors(page);
    const add = new AddProjectPage(page);
    await add.goto();
    const name = uniq('E2E项目');
    const id = await add.create(name);

    expect(id).toMatch(/^\d+$/);
    await expect(page).toHaveURL(new RegExp(`/project/${id}/interface/api`));

    // 删除项目（DELETE）→ GET 返回 404（CRUD 闭环）
    const token = await login();
    const delRes = await fetch(`${BASE}/api/v1/projects/${id}`, {
      method: 'DELETE',
      headers: { Authorization: `Bearer ${token}` },
    });
    expect(delRes.status, '删除项目应成功').toBeLessThan(300);
    const getRes = await fetch(`${BASE}/api/v1/projects/${id}`, {
      headers: { Authorization: `Bearer ${token}` },
    });
    expect(getRes.status, '删除后 GET 应 404').toBe(404);

    expectNoFatalError(errors);
  });
});
