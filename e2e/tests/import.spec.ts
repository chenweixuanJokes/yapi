import { test, expect } from '@playwright/test';
import { uniq } from '../support/random';
import { login, firstGroupId, createProject, createCat } from '../support/api-seed';
import { ProjectDataPage } from '../pages/ProjectDataPage';
import { attachConsoleErrors, expectNoFatalError } from '../support/assert-utils';
import path from 'node:path';

test.describe('数据导入（红区 P3-3）', () => {
  test('导入 OpenAPI 3.1 文档 → 批量建立接口', async ({ page }) => {
    const errors = attachConsoleErrors(page);
    const token = await login();
    const gid = await firstGroupId(token);
    const pid = await createProject(token, gid, uniq('E2E导入项目'));
    await createCat(token, pid, uniq('E2E导入分类'));

    // 数据导入页 → 上传 OpenAPI 3.1 fixture（swagger 插件支持 openapi>=3.0，含 3.1）
    const dataPage = new ProjectDataPage(page, String(pid));
    await dataPage.goto();
    await dataPage.uploadSwagger(path.resolve(__dirname, '../fixtures/openapi31.json'));

    // 验证 OpenAPI 3.1 解析出的接口已建立（/items）
    await page.goto(`/project/${pid}/interface/api`);
    await expect(page.getByText('/items').first()).toBeVisible({ timeout: 15000 });
    expectNoFatalError(errors);
  });
});
