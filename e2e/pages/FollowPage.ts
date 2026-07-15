import type { Page } from '@playwright/test';
import { expect } from '@playwright/test';

/** 关注：项目卡星标 + 关注列表页。 */
export class FollowPage {
  readonly page: Page;
  constructor(page: Page) { this.page = page; }

  /** 在分组项目列表页，点指定项目卡的关注星标。 */
  async toggleFollowOnCard(projectName: string) {
    const card = this.page.locator('.m-card').filter({ hasText: projectName }).first();
    await expect(card).toBeVisible({ timeout: 10000 });
    await card.locator('.card-btns').click();
  }

  async gotoFollowList() {
    await this.page.goto('/follow');
    await this.page.waitForLoadState('domcontentloaded');
  }

  /** 关注列表中是否包含指定项目卡。 */
  async hasInFollowList(projectName: string): Promise<boolean> {
    await this.gotoFollowList();
    return (await this.page.locator('.m-card').filter({ hasText: projectName }).count()) > 0;
  }
}
