/**
 * 响应字段适配：
 * 1. _id <-> id 双向兼容（Java 返回 id，老前端读 _id）
 * 2. camelCase key 加 snake_case 别名（Java 返回 projectId，老前端读 project_id）
 *
 * <p>原 Node 后端用 MongoDB snake_case 字段；Java 后端用 camelCase。
 * 老前端 reducer/组件大量读 snake_case（project_id, group_id, add_time 等）。
 * 本函数递归为 camelCase key 补 snake_case 别名，保留原 key 不破坏 camelCase 引用。
 *
 * <p>默认开启；localStorage YAPI_LEGACY_ID_MAPPING=false 可禁用。
 */
export function remapLegacyId(data) {
  if (typeof localStorage !== 'undefined' && localStorage.getItem('YAPI_LEGACY_ID_MAPPING') === 'false') {
    return data;
  }
  return walk(data);
}

function camelToSnake(key) {
  return key.replace(/[A-Z]/g, (m) => '_' + m.toLowerCase());
}

function isCamel(key) {
  // 含小写后跟大写（如 projectId, addTime），排除全大写（如 URL, HTTP）
  return /[a-z][A-Z]/.test(key);
}

function walk(node) {
  if (node === null || node === undefined) return node;
  if (Array.isArray(node)) return node.map(walk);
  if (typeof node === 'object' && !(node instanceof Date)) {
    const out = {};
    let hasUnderscoreId = false;
    // 先收集原 key（含 _id）
    for (const key of Object.keys(node)) {
      if (key === '_id') {
        hasUnderscoreId = true;
        continue;
      }
      out[key] = walk(node[key]);
    }
    // camelCase key 补 snake_case 别名（前端老代码用 snake_case）
    for (const key of Object.keys(out)) {
      if (isCamel(key)) {
        const snake = camelToSnake(key);
        if (snake !== key && !(snake in out)) {
          out[snake] = out[key];
        }
      }
    }
    // _id <-> id 双向兼容
    if (hasUnderscoreId && node._id !== undefined && out.id === undefined) {
      out.id = node._id;
      out._id = node._id;
    } else if (hasUnderscoreId) {
      out._id = node._id;
    } else if (out.id !== undefined && out.id !== null) {
      out._id = out.id;
    }
    return out;
  }
  return node;
}
