import type { Page } from '@playwright/test';
import { expect } from '@playwright/test';

export class GroupPage {
  readonly page: Page;
  constructor(page: Page) { this.page = page; }

  /** 访问 /group，等待自动重定向到 /group/{firstId}。 */
  async goto() {
    await this.page.goto('/group');
    await this.page.waitForURL(/\/group\/\d+/, { timeout: 15000 });
  }

  /** 当前分组 id（来自 URL）。 */
  currentGroupId(): string {
    const m = this.page.url().match(/\/group\/(\d+)/);
    return m ? m[1] : '';
  }

  /** 左侧分组菜单第一项的名称。 */
  async firstGroupName(): Promise<string> {
    const item = this.page.locator('.group-list .ant-menu-item, .group-list .ant-menu-submenu-title').first();
    return ((await item.textContent()) || '').trim();
  }

  /** 切换到指定名称的分组。 */
  async switchGroup(name: string) {
    await this.page
      .locator('.group-list .ant-menu-item')
      .filter({ hasText: name })
      .first()
      .click();
  }

  /** 断言项目列表 Tab 可见。 */
  async expectProjectListTab() {
    await expect(this.page.getByText('项目列表').first()).toBeVisible({ timeout: 10000 });
  }
}
