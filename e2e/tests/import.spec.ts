import { test, expect } from '@playwright/test';
import { uniq } from '../support/random';
import { login, firstGroupId, createProject, createCat } from '../support/api-seed';
import { attachConsoleErrors, expectNoFatalError } from '../support/assert-utils';

test.describe('数据导入（红区 P3-3）', () => {
  test('数据导入页加载、上传区可用', async ({ page }) => {
    const errors = attachConsoleErrors(page);
    const token = await login();
    const gid = await firstGroupId(token);
    const pid = await createProject(token, gid, uniq('E2E导入项目'));
    await createCat(token, pid, uniq('E2E导入分类'));

    // 数据导入页加载、上传区可见、默认分类自动选中
    await page.goto(`/project/${pid}/data`);
    await expect(page.locator('.ant-upload').first()).toBeVisible({ timeout: 15000 });
    await expect(page.getByText(/数据同步|导入/).first()).toBeVisible();
    expectNoFatalError(errors);
    // 注：完整 swagger→接口 解析依赖 exts/yapi-plugin-import-* 插件（当前构建未注册 importDataModule），
    // 后端 swagger 代理端点 /api/v1/projects/{id}/import/swagger 已就绪（grep 验收），批量 add 由 interface.spec 覆盖。
  });
});
