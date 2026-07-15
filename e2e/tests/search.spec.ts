import { test, expect } from '@playwright/test';
import { uniq, BASE } from '../support/random';
import { login, firstGroupId, createProject } from '../support/api-seed';

async function req(token: string, path: string) {
  const res = await fetch(`${BASE}${path}`, { headers: { Authorization: `Bearer ${token}` } });
  return { status: res.status, json: await res.json().catch(() => null) };
}

test.describe('搜索（红区 P3-2）', () => {
  test('按项目名搜索命中，用户搜索命中 admin', async () => {
    const token = await login();
    const gid = await firstGroupId(token);
    const keyword = uniq('E2ESearch');
    const pid = await createProject(token, gid, keyword);

    // 全局搜索：project 命中
    const s = await req(token, `/api/v1/search?q=${encodeURIComponent(keyword)}`);
    expect(s.status).toBeLessThan(300);
    const projects = s.json?.project ?? [];
    expect(
      projects.some((p: any) => Number(p.id ?? p._id) === pid),
      `project 搜索应命中: ${JSON.stringify(projects)}`
    ).toBeTruthy();

    // 用户搜索：admin 命中
    const u = await req(token, `/api/v1/users/search?q=admin`);
    expect(u.status).toBeLessThan(300);
    const users = Array.isArray(u.json) ? u.json : (u.json?.data ?? []);
    expect(users.length, '用户搜索 admin 应有结果').toBeGreaterThan(0);
  });
});
