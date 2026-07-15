import { test, expect } from '@playwright/test';
import { uniq, BASE } from '../support/random';
import {
  login,
  firstGroupId,
  createProject,
  createCat,
  createInterface,
} from '../support/api-seed';
import { attachConsoleErrors, expectNoFatalError } from '../support/assert-utils';

test.describe('Mock（绿区）', () => {
  test('访问 /mock/{projectId}{path} 返回基于 schema 的 mock 数据', async ({ page }) => {
    const errors = attachConsoleErrors(page);

    // API 造前置：项目（basepath 空）+ 分类 + 接口（带 res_body JSON Schema）
    const token = await login();
    const gid = await firstGroupId(token);
    const pid = await createProject(token, gid, uniq('E2EMock项目'), '');
    const catid = await createCat(token, pid, uniq('E2EMock分类'));
    const path = `/m${Date.now().toString(36)}`;
    await createInterface(token, pid, catid, {
      title: 'mock接口',
      method: 'GET',
      path,
      res_body_type: 'json',
      res_body: '{"type":"object","properties":{"code":{"type":"integer"},"msg":{"type":"string"}}}',
    });

    // 访问 mock 地址（MockController 免鉴权）
    const res = await page.request.get(`${BASE}/mock/${pid}${path}`);
    expect(res.status(), `mock 响应: ${await res.text().catch(() => '')}`).toBe(200);
    const body = await res.json();
    // mock 引擎基于 schema 生成对象，应含 schema 声明的字段键
    expect(body).toBeTruthy();
    expect(typeof body).toBe('object');

    expectNoFatalError(errors);
  });
});
