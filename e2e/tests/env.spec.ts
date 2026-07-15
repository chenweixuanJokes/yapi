import { test, expect } from '@playwright/test';
import { uniq, BASE } from '../support/random';
import { login, firstGroupId, createProject } from '../support/api-seed';

async function req(token: string, method: string, path: string, body?: unknown) {
  const res = await fetch(`${BASE}${path}`, {
    method,
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
    body: body ? JSON.stringify(body) : undefined,
  });
  return { status: res.status, json: await res.json().catch(() => null) };
}

test.describe('环境配置（红区 P3-1）', () => {
  test('保存环境→读取→L2 字段比对', async () => {
    const token = await login();
    const gid = await firstGroupId(token);
    const pid = await createProject(token, gid, uniq('E2E环境项目'));

    const env = [
      {
        name: '本地',
        domain: 'http://localhost:3000',
        header: [{ name: 'X-Test', value: '1' }],
        global: [{ name: 'g', value: 'v' }],
      },
    ];

    // PUT 保存
    const put = await req(token, 'PUT', `/api/v1/projects/${pid}/env`, { env });
    expect(put.status, `保存环境: ${JSON.stringify(put.json)}`).toBeLessThan(300);

    // GET 读取并 L2 比对
    const get = await req(token, 'GET', `/api/v1/projects/${pid}/env`);
    expect(get.status).toBeLessThan(300);
    const got = get.json?.env;
    expect(Array.isArray(got), `env 应为数组: ${JSON.stringify(got)}`).toBeTruthy();
    expect(got[0]?.name).toBe('本地');
    expect(got[0]?.domain).toBe('http://localhost:3000');
  });
});
