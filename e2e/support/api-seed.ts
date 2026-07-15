import { BASE, ADMIN } from './random';

/** 直接调 Java 后端 API 造/清理测试数据（绕过 UI，用于前置数据准备）。 */
async function req(token: string, method: string, path: string, body?: unknown): Promise<any> {
  const res = await fetch(`${BASE}${path}`, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });
  const text = await res.text();
  let json: any = null;
  try { json = text ? JSON.parse(text) : null; } catch { /* 非 JSON */ }
  if (!res.ok) throw new Error(`[api-seed] ${method} ${path} -> ${res.status}: ${text}`);
  return json;
}

const idOf = (j: any) => (j && (j.id ?? j._id)) ?? null;

export async function login(email = ADMIN.email, password = ADMIN.password): Promise<string> {
  const j = await req('', 'POST', '/api/v1/auth/login', { email, password });
  return j.token;
}

export async function firstGroupId(token: string): Promise<number> {
  const j = await req(token, 'GET', '/api/v1/groups');
  const list = Array.isArray(j) ? j : (j?.list ?? j?.data ?? []);
  if (!list.length) throw new Error('[api-seed] 没有可用分组');
  return Number(idOf(list[0]));
}

export async function createProject(
  token: string,
  groupId: number,
  name: string,
  basepath = ''
): Promise<number> {
  const j = await req(token, 'POST', '/api/v1/projects', {
    name, group_id: groupId, basepath, desc: 'e2e seeded', project_type: 'private',
  });
  return Number(idOf(j));
}

export async function deleteProject(token: string, id: number): Promise<void> {
  await req(token, 'DELETE', `/api/v1/projects/${id}`);
}

export async function createCat(token: string, projectId: number, name: string): Promise<number> {
  const j = await req(token, 'POST', `/api/v1/projects/${projectId}/categories`, {
    name, desc: '', project_id: projectId,
  });
  return Number(idOf(j));
}

export async function createInterface(
  token: string,
  projectId: number,
  catid: number,
  overrides: Record<string, unknown> = {}
): Promise<number> {
  const body = {
    project_id: projectId,
    catid,
    title: 'e2e接口',
    method: 'GET',
    path: '/test',
    status: 'undone',
    desc: '',
    req_query: [],
    req_headers: [],
    req_params: [],
    req_body_type: 'json',
    req_body_other: '{"type":"object","properties":{"a":{"type":"string"}}}',
    res_body_type: 'json',
    res_body_is_json_schema: true,
    res_body: '{"type":"object","properties":{"code":{"type":"integer"},"msg":{"type":"string"}}}',
    ...overrides,
  };
  const j = await req(token, 'POST', '/api/v1/interfaces', body);
  return Number(idOf(j));
}

export async function deleteInterface(token: string, id: number): Promise<void> {
  await req(token, 'DELETE', `/api/v1/interfaces/${id}`);
}

export async function followProject(token: string, projectId: number): Promise<void> {
  await req(token, 'POST', `/api/v1/users/me/follows/${projectId}`);
}

export async function unfollowProject(token: string, projectId: number): Promise<void> {
  await req(token, 'DELETE', `/api/v1/users/me/follows/${projectId}`);
}
