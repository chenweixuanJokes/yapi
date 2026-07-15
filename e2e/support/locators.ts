import type { Page, Locator } from '@playwright/test';

/**
 * antd Button 会对相邻中文字符自动插入空格（autoInsertSpace），
 * 例如 "登录" 渲染为 "登 录"、"保存" → "保 存"。
 * 本 helper 在每个字符间允许空白，兼容有无空格两种渲染，避免按文本定位中文按钮时超时。
 */
export function button(page: Page, name: string): Locator {
  const pattern = Array.from(name).join('\\s*');
  return page.getByRole('button', { name: new RegExp(pattern) });
}

/** 同上，按名称定位 tab（antd Tabs 也可能有同样的空白插入）。 */
export function tab(page: Page, name: string): Locator {
  const pattern = Array.from(name).join('\\s*');
  return page.getByRole('tab', { name: new RegExp(pattern) });
}

/** 同上，按名称定位 menuitem / 通用文本（用于菜单项、链接等中文文案）。 */
export function byText(page: Page, text: string): Locator {
  const pattern = Array.from(text).join('\\s*');
  return page.getByText(new RegExp(pattern));
}
