import type { Page } from '@playwright/test';
import { expect } from '@playwright/test';
import { button, tab } from '../support/locators';

/** 接口运行页（接口详情 → 运行 Tab）。依赖 page.addInitScript 注入 mock crossRequest。 */
export class RunPage {
  readonly page: Page;

  constructor(page: Page) {
    this.page = page;
  }

  async goto(projectId: string, interfaceId: string) {
    await this.page.goto(`/project/${projectId}/interface/api/${interfaceId}`);
    await tab(this.page, '运行').click();
    // 等运行页 Postman 渲染
    await expect(this.page.locator('.interface-test, .caseContainer').first()).toBeVisible({ timeout: 15000 });
  }

  async send() {
    await button(this.page, '发送').click();
  }

  async waitForResponse() {
    await expect(this.page.locator('.res-code, .pretty-editor-body').first()).toBeVisible({ timeout: 10000 });
  }

  async resStatusText(): Promise<string> {
    return ((await this.page.locator('.res-code').first().textContent()) || '').trim();
  }
}
