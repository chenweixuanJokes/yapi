import { test, expect } from '@playwright/test';
import { uniq, BASE } from '../support/random';
import { login } from '../support/api-seed';
import { AddProjectPage } from '../pages/ProjectPage';
import { InterfacePage } from '../pages/InterfacePage';
import { attachConsoleErrors, expectNoFatalError } from '../support/assert-utils';

test.describe('接口管理（绿区）', () => {
  test('建项目→建分类→建接口→查看页 L2 字段（method/path）', async ({ page }) => {
    const errors = attachConsoleErrors(page);

    // 1) 建项目（完整 UI 闭环）
    const add = new AddProjectPage(page);
    await add.goto();
    const projectId = await add.create(uniq('E2E接口项目'));
    expect(projectId).toMatch(/^\d+$/);

    // 2) 建分类
    const iface = new InterfacePage(page, projectId);
    await iface.gotoList();
    const catName = uniq('E2E分类');
    await iface.addCategory(catName);

    // 3) 建接口（提交后自动跳转详情页）
    const ifaceTitle = uniq('E2E接口');
    const ifacePath = `/e2e${Date.now().toString(36)}`;
    const ifaceId = await iface.addInterface({ title: ifaceTitle, path: ifacePath, method: 'GET' });
    expect(ifaceId).toMatch(/^\d+$/);

    // 4) L2：详情页 method 正确，路径含 ifacePath
    const method = await iface.viewMethod();
    expect(method).toContain('GET');
    const pathText = await iface.viewPath();
    expect(pathText).toContain(ifacePath);

    // 5) 回列表，确认接口出现在表格（L1）
    await iface.gotoList();
    await expect(page.locator('a').filter({ hasText: ifaceTitle }).first()).toBeVisible({
      timeout: 10000,
    });

    // 6) 删除接口（DELETE）→ 列表不再包含（CRUD 闭环）
    const delRes = await fetch(`${BASE}/api/v1/interfaces/${ifaceId}`, {
      method: 'DELETE',
      headers: { Authorization: `Bearer ${await login()}` },
    });
    expect(delRes.status, '删除接口应成功').toBeLessThan(300);
    await iface.gotoList();
    await expect(page.locator('a').filter({ hasText: ifaceTitle })).toHaveCount(0);

    expectNoFatalError(errors);
  });
});
