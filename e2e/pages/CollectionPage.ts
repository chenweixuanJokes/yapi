import type { Page } from '@playwright/test';
import { expect } from '@playwright/test';
import { button, tab } from '../support/locators';

/** 测试集合（Collection）。 */
export class CollectionPage {
  readonly page: Page;
  readonly projectId: string;

  constructor(page: Page, projectId: string) {
    this.page = page;
    this.projectId = projectId;
  }

  async goto() {
    await this.page.goto(`/project/${this.projectId}/interface/api`);
    await expect(this.page.getByText(/全部接口共/).first()).toBeVisible({ timeout: 15000 });
  }

  async switchToCollectionTab() {
    await tab(this.page, '测试集合').click();
    await expect(button(this.page, '添加集合')).toBeVisible({ timeout: 10000 });
  }

  async addCollection(name: string, desc = '') {
    await button(this.page, '添加集合').click();
    const modal = this.page.locator('.ant-modal').last();
    await expect(modal).toBeVisible();
    await this.page.getByRole('textbox', { name: /集合名/ }).fill(name);
    if (desc) await this.page.getByRole('textbox', { name: /简介/ }).fill(desc);
    await modal.locator('.ant-btn-primary').last().click();
    await expect(modal).toBeHidden({ timeout: 10000 });
  }

  async hasCollection(name: string): Promise<boolean> {
    return (await this.page.locator('.col-list-tree').getByText(name).count()) > 0;
  }
}
