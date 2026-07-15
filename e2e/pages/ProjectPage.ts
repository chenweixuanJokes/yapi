import type { Page } from '@playwright/test';
import { button } from '../support/locators';

/** /add-project 新建项目页。 */
export class AddProjectPage {
  readonly page: Page;
  constructor(page: Page) { this.page = page; }

  async goto() {
    await this.page.goto('/add-project');
    await this.projectNameInput().waitFor({ state: 'visible', timeout: 15000 });
  }

  // @ant-design/compatible 的 Form 不渲染 .ant-form-item，改用 accessible name 定位
  projectNameInput() {
    return this.page.getByRole('textbox', { name: /项目名称/ });
  }

  async fillName(name: string) {
    await this.projectNameInput().fill(name);
  }

  /** 打开"所属分组"下拉并选第一项。 */
  async selectFirstGroup() {
    const select = this.page.getByRole('combobox', { name: /所属分组/ });
    await select.click();
    await this.page.locator('.ant-select-item-option').first().click();
  }

  async submit() {
    await button(this.page, '创建项目').click();
  }

  /** 建项目：填名 + 提交（所属分组默认已选第一项），等待跳转接口列表页，返回 project id。 */
  async create(name: string): Promise<string> {
    await this.fillName(name);
    await this.submit();
    await this.page.waitForURL(/\/project\/\d+\/interface\/api/, { timeout: 20000 });
    const m = this.page.url().match(/\/project\/(\d+)\/interface/);
    return m ? m[1] : '';
  }
}
