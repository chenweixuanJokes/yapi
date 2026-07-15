let counter = 0;

/** 生成带时间戳+随机串+计数器的唯一标识，用于不清库策略下避免数据冲突。 */
export function uniq(prefix: string): string {
  counter += 1;
  const ts = Date.now().toString(36);
  const r = Math.floor(Math.random() * 1e6).toString(36);
  return `${prefix}-${ts}-${r}-${counter}`;
}

export const BASE = process.env.E2E_BASE_URL || 'http://localhost:3000';

export const ADMIN = {
  email: process.env.YAPI_ADMIN_ACCOUNT || 'admin@admin.com',
  password: process.env.YAPI_ADMIN_PASSWORD || 'ymfe.org',
};

/** 测试用户默认密码（注册时用）。 */
export const TESTER_PASSWORD = 'test123456';
