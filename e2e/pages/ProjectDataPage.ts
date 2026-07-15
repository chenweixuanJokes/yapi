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
    await expect(this.page.locator('.ant-select').filter({ hasText: /导入|Swagger|数据/ }).first()).toBeVisible({
      timeout: 15000,
    });
  }

  /** 选择默认分类（导入接口归入该分类）。 */
  async selectCategory(name: string) {
    const select = this.page.locator('.ant-select').filter({ hasText: '请选择数据导入的默认分类' }).first();
    await select.click();
    await this.page.getByTitle(name).first().click();
  }

  /** 上传 swagger 文件并处理可能的 merge 确认弹窗，等待导入处理。 */
  async uploadSwagger(filePath: string) {
    await this.page.locator('.ant-upload input[type="file"]').first().setInputFiles(filePath);
    const confirm = this.page.locator('.ant-modal-confirm, .dataImport-confirm').last();
    try {
      await confirm.waitFor({ state: 'visible', timeout: 4000 });
      await confirm.locator('.ant-btn-primary').click();
    } catch {
      /* 非 merge 模式无确认框 */
    }
    await this.page.waitForTimeout(5000);
  }
}
