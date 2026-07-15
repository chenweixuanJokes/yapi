import { request } from '@playwright/test';
import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';

const BASE = process.env.E2E_BASE_URL || 'http://localhost:3000';
const ADMIN_EMAIL = process.env.YAPI_ADMIN_ACCOUNT || 'admin@admin.com';
const ADMIN_PASS = process.env.YAPI_ADMIN_PASSWORD || 'ymfe.org';
const ADMIN_AUTH = resolve(__dirname, '.auth/admin.json');
const TESTER_AUTH = resolve(__dirname, '.auth/tester.json');

/** 写一份 storageState（仅 localStorage.token），供已登录 project 复用。 */
function writeState(path: string, token: string) {
  const state = {
    cookies: [],
    origins: [
      { origin: BASE, localStorage: [{ name: 'token', value: token }] },
    ],
  };
  mkdirSync(dirname(path), { recursive: true });
  writeFileSync(path, JSON.stringify(state, null, 2));
}

async function main() {
  const ctx = await request.newContext({ baseURL: BASE });

  // 1) admin 登录，拿 JWT
  const loginRes = await ctx.post('/api/v1/auth/login', {
    data: { email: ADMIN_EMAIL, password: ADMIN_PASS },
  });
  if (!loginRes.ok()) {
    const body = await loginRes.text().catch(() => '');
    throw new Error(
      `[globalSetup] admin login failed: ${loginRes.status()} ${body}`
    );
  }
  const adminToken = (await loginRes.json()).token;
  writeState(ADMIN_AUTH, adminToken);
  console.log('[globalSetup] admin auth written');

  // 2) 注册第二账号（成员权限测试用；注册不依赖邮件）
  const rnd = Math.floor(Math.random() * 1e9).toString(36);
  const testerEmail = `tester${rnd}@e2e.test`;
  try {
    const regRes = await ctx.post('/api/v1/auth/register', {
      data: { username: `tester${rnd}`, email: testerEmail, password: 'test123456' },
    });
    if (regRes.ok()) {
      writeState(TESTER_AUTH, (await regRes.json()).token);
      console.log('[globalSetup] tester auth written:', testerEmail);
    } else {
      console.log('[globalSetup] tester register status:', regRes.status());
    }
  } catch (e) {
    console.log('[globalSetup] tester register skipped:', e);
  }

  await ctx.dispose();
}

export default main;
