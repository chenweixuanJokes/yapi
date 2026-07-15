import type { Page } from '@playwright/test';
import { expect } from '@playwright/test';

/** L0：在 page 上挂载 console/pageerror 收集器，返回错误数组。 */
export function attachConsoleErrors(page: Page): string[] {
  const errors: string[] = [];
  page.on('console', msg => {
    if (msg.type() === 'error') errors.push(msg.text());
  });
  page.on('pageerror', err => errors.push(String(err)));
  return errors;
}

/** 已知噪音正则：favicon / DevTools 提示 / cross-request 扩展缺失 / antd 警告 /
 *  浏览器网络层资源日志（Failed to load resource + HTTP 状态码，如未登录 401、图片 404，非 JS 异常）。 */
const NOISE =
  /favicon|DevTools|cross-request|Download the React DevTools|Warning: \[antd|Warning: Ant Design|findDOMNode|componentWillMount|deprecated|Failed to load resource|status of \d|ERR_/i;

/** L0：断言无致命 console 错误（过滤已知噪音）。 */
export function expectNoFatalError(errors: string[]): void {
  const fatal = errors.filter(e => !NOISE.test(e));
  expect(fatal, `console fatal errors:\n${fatal.join('\n')}`).toEqual([]);
}

/** L1：断言操作后出现 antd 成功 toast（可选文案包含）。 */
export async function expectToastSuccess(
  page: Page,
  text?: string
): Promise<void> {
  const toast = page.locator('.ant-message-notice-content').first();
  await expect(toast).toBeVisible({ timeout: 8000 });
  if (text) await expect(toast).toContainText(text);
}

/** L1：等待并断言 antd Modal 确认弹窗出现。 */
export async function expectConfirmModal(page: Page): Promise<void> {
  await expect(
    page.locator('.ant-modal-confirm, .ant-modal-content').last()
  ).toBeVisible({ timeout: 5000 });
}
