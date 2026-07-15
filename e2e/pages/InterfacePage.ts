import type { Page } from '@playwright/test';
import { expect } from '@playwright/test';
import { button } from '../support/locators';

/** 接口模块：分类/接口 CRUD + 查看（View）字段读取（L2）。 */
export class InterfacePage {
  readonly page: Page;
  readonly projectId: string;

  constructor(page: Page, projectId: string) {
    this.page = page;
    this.projectId = projectId;
  }

  async gotoList() {
    await this.page.goto(`/project/${this.projectId}/interface/api`);
    // 接口列表页稳定标识：标题"全部接口共 (N) 个"
    await expect(this.page.getByText(/全部接口共/).first()).toBeVisible({ timeout: 15000 });
  }

  /** 新建分类（点"添加分类"→ Modal 填名 → 提交）。 */
  async addCategory(name: string) {
    await button(this.page, '添加分类').first().click();
    const modal = this.page.locator('.ant-modal').last();
    await expect(modal).toBeVisible();
    await this.page.getByPlaceholder('分类名称').fill(name);
    await modal.locator('.ant-btn-primary').last().click();
    await expect(modal).toBeHidden({ timeout: 10000 });
    await this.page.waitForTimeout(500); // 等菜单刷新
  }

  /** 新建接口（点"添加接口"→ Modal 填名/路径 → 提交），等待跳转接口详情，返回接口 id。 */
  async addInterface(opts: { title: string; path: string; method?: string }): Promise<string> {
    await button(this.page, '添加接口').first().click();
    const modal = this.page.locator('.ant-modal').last();
    await expect(modal).toBeVisible();
    await this.page.getByPlaceholder('接口名称').fill(opts.title);
    // method 默认 GET；非 GET 时在 path 前 addonBefore 的 Select 里选
    if (opts.method && opts.method !== 'GET') {
      await modal.locator('.ant-input-group-addon .ant-select, .ant-input-group-wrapper .ant-select')
        .first().click();
      await this.page.locator('.ant-select-item-option').filter({ hasText: opts.method }).click();
    }
    await this.page.getByPlaceholder('/path').fill(opts.path);
    await modal.locator('.ant-btn-primary').last().click();
    await this.page.waitForURL(/\/interface\/api\/\d+/, { timeout: 15000 });
    const m = this.page.url().match(/\/interface\/api\/(\d+)/);
    return m ? m[1] : '';
  }

  /** 在接口列表页点指定标题的接口进入查看页。 */
  async openInterfaceByTitle(title: string) {
    await this.gotoList();
    await this.page.locator('a').filter({ hasText: title }).first().click();
    await this.page.waitForURL(/\/interface\/api\/\d+/, { timeout: 15000 });
    await expect(this.page.locator('h2.interface-title, .caseContainer').first()).toBeVisible({
      timeout: 15000,
    });
  }

  // —— View 页字段读取（L2 强校验）——
  async viewMethod(): Promise<string> {
    return ((await this.page.locator('.tag-method').first().textContent()) || '').trim();
  }

  async viewPath(): Promise<string> {
    // 接口路径行：method 标签后的完整路径文本
    const row = this.page.locator('.caseContainer .row, .interface-content .row')
      .filter({ hasText: '接口路径' }).first();
    return ((await row.textContent()) || '').trim();
  }
}
