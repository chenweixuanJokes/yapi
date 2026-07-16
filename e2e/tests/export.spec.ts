import { test, expect } from '@playwright/test';
import { uniq, BASE } from '../support/random';
import { login, firstGroupId, createProject, createCat, createInterface } from '../support/api-seed';

async function req(token: string, path: string) {
  const res = await fetch(`${BASE}${path}`, { headers: { Authorization: `Bearer ${token}` } });
  return { status: res.status, json: await res.json().catch(() => null) };
}

test.describe('数据导出（红区）', () => {
  test('导出 json 接口列表 + swagger 2.0', async () => {
    const token = await login();
    const gid = await firstGroupId(token);
    const pid = await createProject(token, gid, uniq('E2E导出项目'));
    const catid = await createCat(token, pid, uniq('E2E导出分类'));
    const exportPath = `/export${Date.now().toString(36)}`;
    await createInterface(token, pid, catid, { title: '导出接口', method: 'GET', path: exportPath });

    // json 导出：接口列表含导出的接口
    const json = await req(token, `/api/plugin/export?type=json&pid=${pid}`);
    expect(json.status, `json 导出: ${JSON.stringify(json.json)?.slice(0, 100)}`).toBeLessThan(300);
    const list = Array.isArray(json.json) ? json.json : (json.json?.list ?? []);
    expect(list.some((i: any) => i.path === exportPath), 'json 应含导出的接口').toBeTruthy();

    // swagger 2.0 导出
    const sw = await req(token, `/api/plugin/exportSwagger?type=OpenAPIV2&pid=${pid}`);
    expect(sw.status).toBeLessThan(300);
    expect(sw.json?.swagger, '应为 swagger 2.0').toBe('2.0');
    expect(sw.json?.paths, '应含 paths').toBeTruthy();
    expect(JSON.stringify(sw.json.paths), 'swagger paths 应含导出接口').toContain(exportPath);
  });
});
