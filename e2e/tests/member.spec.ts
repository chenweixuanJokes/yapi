import { test, expect } from '@playwright/test';
import { uniq, BASE } from '../support/random';
import { login, firstGroupId, createProject } from '../support/api-seed';

async function req(token: string, method: string, path: string, body?: unknown) {
  const res = await fetch(`${BASE}${path}`, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: body ? JSON.stringify(body) : undefined,
  });
  return { status: res.status, json: await res.json().catch(() => null) };
}

test.describe('项目成员（绿区，API 级）', () => {
  // 注：UI「按用户名搜索加成员」依赖红区 /api/user/search，待 P3 后补 UI 用例；此处先验证已就绪的成员接口。
  test('添加成员→改角色→列表含→删除成员', async () => {
    const adminToken = await login();
    const gid = await firstGroupId(adminToken);
    const pid = await createProject(adminToken, gid, uniq('E2E成员项目'));

    // 注册第二个用户作为被加成员
    const email = uniq('tester') + '@e2e.test';
    const reg = await req('', 'POST', '/api/v1/auth/register', {
      username: 'tester', email, password: 'test123456',
    });
    const testerUid = reg.json?.user?.id;
    expect(testerUid, `注册响应: ${JSON.stringify(reg.json)}`).toBeTruthy();

    // 添加成员（DTO 字段是 member_uids 数组）
    const add = await req(adminToken, 'POST', `/api/v1/projects/${pid}/members`, { member_uids: [testerUid], role: 'guest' });
    expect(add.status, `加成员: ${JSON.stringify(add.json)}`).toBeLessThan(300);
    expect(
      (add.json?.add_members ?? []).some((m: any) => Number(m.uid) === testerUid),
      `加成员结果: ${JSON.stringify(add.json)}`
    ).toBeTruthy();

    // 改角色
    const role = await req(adminToken, 'PUT', `/api/v1/projects/${pid}/members/${testerUid}/role`, { role: 'dev' });
    expect(role.status, `改角色: ${JSON.stringify(role.json)}`).toBeLessThan(300);

    // 成员列表应包含 tester
    const list = await req(adminToken, 'GET', `/api/v1/projects/${pid}/members`);
    const members = Array.isArray(list.json) ? list.json : (list.json?.list ?? list.json?.data ?? []);
    expect(
      members.some((m: any) => Number(m.uid ?? m.user_id) === testerUid),
      `成员列表: ${JSON.stringify(members)}`
    ).toBeTruthy();

    // 删除成员
    const del = await req(adminToken, 'DELETE', `/api/v1/projects/${pid}/members/${testerUid}`);
    expect(del.status).toBeLessThan(300);
  });
});
