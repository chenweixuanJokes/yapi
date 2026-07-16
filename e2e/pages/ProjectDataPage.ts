import type { Page } from '@playwright/test';
import { expect } from '@playwright/test';

/** 数据导入页（/project/:id/data）。 */
export class ProjectDataPage {
  readonly page: Page;
  readonly projectId: string;

  constructor(page: Page, projectId: string) {
    this.page = page;
    this.projectId = projectId;
  }

  async goto() {
    await this.page.goto(`/project/${this.projectId}/data`);
    await expect(this.page.locator('.ant-upload').first()).toBeVisible({ timeout: 15000 });
  }

  /** 上传 swagger/openapi 文件并完成导入流程（解析→merge 确认→批量 add）。
   *  分类需已默认选中（selectCatid）；merge 模式弹确认框。 */
  async uploadSwagger(filePath: string) {
    await this.page.locator('.ant-upload input[type="file"]').first().setInputFiles(filePath);
    // merge 确认框在 swagger 解析 + list_by_update 之后弹出（约 8s）
    const confirm = this.page.locator('.ant-modal-confirm, [class*=dataImport-confirm]').last();
    await confirm.waitFor({ state: 'visible', timeout: 12000 });
    await this.page.locator('.ant-modal-confirm-btns .ant-btn-primary, .ant-modal-confirm button').last().click();
    // 等批量 add 完成
    await this.page.waitForTimeout(9000);
  }
}
