import type { Page } from '@playwright/test';
import { expect } from '@playwright/test';
import { tab } from '../support/locators';

/** 项目 Token 配置页。 */
export class TokenPage {
  readonly page: Page;
  readonly projectId: string;

  constructor(page: Page, projectId: string) {
    this.page = page;
    this.projectId = projectId;
  }

  async goto() {
    await this.page.goto(`/project/${this.projectId}/setting`);
    await expect(this.page.locator('.ant-tabs').first()).toBeVisible({ timeout: 15000 });
  }

  async openTokenTab() {
    await tab(this.page, 'token配置').click();
    await expect(this.page.locator('.token-message').first()).toBeVisible({ timeout: 10000 });
  }

  async getToken(): Promise<string> {
    const el = this.page.locator('.token-message').first();
    // token 值异步填入，等待非空
    await expect(el).not.toBeEmpty({ timeout: 10000 });
    return ((await el.textContent()) || '').trim();
  }

  async refresh() {
    await this.page.locator('.anticon-reload').first().click();
    const confirm = this.page.locator('.ant-modal-confirm');
    await expect(confirm).toBeVisible({ timeout: 5000 });
    await confirm.locator('.ant-btn-primary').click();
  }
}
