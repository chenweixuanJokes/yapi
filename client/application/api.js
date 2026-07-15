import axios from 'axios';
import { message } from 'antd';
import { remapLegacyId } from './idRemap';

/**
 * 集中式 axios 配置（挂到默认 axios 实例）。
 *
 * <p>后端 Java 版契约：成功直接返回 body（HTTP 2xx），失败返回 RFC 9457 Problem Details。
 * 前端老代码期望 { errcode, errmsg, data } 包裹层（见 messageMiddleware.js）。
 * 本拦截器在两者之间做适配。
 *
 * <p>关键：拦截器挂到 axios 默认实例（而非 axios.create），这样项目里所有
 * `import axios from 'axios'`（containers/components/reducer 各处）都自动走拦截器，
 * 无需逐个改 import 路径。本模块在 index.js → plugin 之前被 import 一次即生效。
 *
 * <p>未登录统一映射 errcode=40011（与原 Node 版一致）。
 */
axios.defaults.timeout = 120000;
axios.defaults.withCredentials = true;
const api = axios;

// 请求拦截器：注入 JWT + URL 重写（老 Node 契约 → Java 新契约）
api.interceptors.request.use(cfg => {
  const token = localStorage.getItem('token');
  if (token) {
    cfg.headers = cfg.headers || {};
    cfg.headers.Authorization = `Bearer ${token}`;
  }
  const rewritten = rewriteUrl(cfg.url, cfg.params, cfg.data);
  cfg.__origUrl = cfg.url; // 保留原始路径，响应拦截器按此做特殊适配
  cfg.url = rewritten.url;
  cfg.params = rewritten.params;
  if (rewritten.method) cfg.method = rewritten.method; // 部分 cat 接口需 PUT/DELETE
  return cfg;
});

/**
 * 把老 Node 版路径（/api/xxx）重写为 Java 后端新路径（/api/v1/xxx）。
 *
 * <p>后端只实现了基础 CRUD，未实现的接口保留原样（会 404，前端相应功能不可用）。
 * 本表覆盖核心流程：登录/注册/用户、分组、项目、接口、日志、关注。
 */
function rewriteUrl(url, params, data) {
  const result = { url: url, params: params || {}, method: undefined };
  if (!url || typeof url !== 'string') return result;

  // 已是新路径，直接返回
  if (url.startsWith('/api/v1/') || url.startsWith('/mock/')) return result;

  // 处理带 query string 的 URL
  const qIdx = url.indexOf('?');
  const base = qIdx >= 0 ? url.substring(0, qIdx) : url;
  const queryStr = qIdx >= 0 ? url.substring(qIdx + 1) : '';
  const query = parseQuery(queryStr);

  let mapped = base;
  const newParams = { ...(params || {}) };

  // 精确映射表
  switch (base) {
    // user / auth
    case '/api/user/login':       mapped = '/api/v1/auth/login'; break;
    case '/api/user/login_by_ldap': mapped = '/api/v1/auth/ldap'; break;
    case '/api/user/reg':         mapped = '/api/v1/auth/register'; break;
    case '/api/user/status':      mapped = '/api/v1/auth/me'; break;
    case '/api/user/logout':      mapped = '/api/v1/auth/me'; break; // 无登出端点，前端清 token 即可
    case '/api/user/up_study':    mapped = '/api/v1/users/me/study'; break;
    case '/api/user/find':        mapped = `/api/v1/users/${query.id || params.id || ''}`; break;

    // group
    case '/api/group/list':       mapped = '/api/v1/groups'; break;
    case '/api/group/get_mygroup': mapped = '/api/v1/groups'; break; // 返回数组，拦截器取首元素
    case '/api/group/get':        mapped = `/api/v1/groups/${query.id || params.id || (data && data.id) || ''}`; break;
    case '/api/group/up':         mapped = `/api/v1/groups/${(data && data.id) || query.id || params.id || ''}`; result.method = 'PUT'; break;
    case '/api/group/del':        mapped = `/api/v1/groups/${(data && data.id) || query.id || params.id || ''}`; result.method = 'DELETE'; break;
    case '/api/group/get_member_list': mapped = `/api/v1/groups/${query.id || params.id || (data && data.id) || ''}/members`; break;
    case '/api/group/add_member': mapped = `/api/v1/groups/${(data && data.group_id) || (data && data.id) || ''}/members`; break;
    case '/api/group/change_member_role': mapped = `/api/v1/groups/${(data && data.group_id) || (data && data.id) || ''}/members/${(data && data.member_uid) || (data && data.uid) || ''}/role`; break;

    // project
    case '/api/project/add':      mapped = '/api/v1/projects'; break;
    case '/api/project/check_project_name': mapped = `/api/v1/projects/check?name=${encodeURIComponent(params.name || '')}&group_id=${encodeURIComponent(params.group_id || '')}`; break;
    case '/api/project/copy':     mapped = '/api/v1/projects'; break;
    case '/api/project/list':     mapped = '/api/v1/projects'; newParams.groupId = newParams.groupId || query.group_id || params.group_id || params.groupId; break;
    case '/api/project/get':      mapped = `/api/v1/projects/${query.id || params.id || (data && data.id) || ''}`; break;
    case '/api/project/up':       mapped = `/api/v1/projects/${(data && data.id) || query.id || params.id || ''}`; result.method = 'PUT'; break;
    case '/api/project/del':      mapped = `/api/v1/projects/${(data && data.id) || query.id || params.id || ''}`; result.method = 'DELETE'; break;
    case '/api/project/get_member_list': mapped = `/api/v1/projects/${query.id || params.id || (data && data.id) || ''}/members`; break;
    case '/api/project/add_member': mapped = `/api/v1/projects/${(data && data.id) || query.id || params.id || ''}/members`; break;
    case '/api/project/del_member': mapped = `/api/v1/projects/${(data && data.id) || query.id || params.id || ''}/members/${(data && data.member_uid) || ''}`; result.method = 'DELETE'; break;
    case '/api/project/change_member_role': mapped = `/api/v1/projects/${(data && data.id) || query.id || params.id || ''}/members/${(data && data.member_uid) || ''}/role`; result.method = 'PUT'; break;

    // interface
    case '/api/interface/list':   mapped = '/api/v1/interfaces'; newParams.projectId = newParams.projectId || query.project_id || params.project_id || params.projectId; break;
    case '/api/interface/get':    mapped = `/api/v1/interfaces/${query.id || params.id || (data && data.id) || ''}`; break;
    case '/api/interface/save':   mapped = '/api/v1/interfaces'; break;
    case '/api/interface/add':    mapped = '/api/v1/interfaces'; break;
    case '/api/interface/up':     mapped = `/api/v1/interfaces/${(data && data.id) || query.id || params.id || ''}`; result.method = 'PUT'; break;
    case '/api/interface/del':    mapped = `/api/v1/interfaces/${(data && data.id) || query.id || params.id || ''}`; result.method = 'DELETE'; break;

    // interface category（接口分类）。后端：/api/v1/projects/{pid}/categories[/{cid}]
    case '/api/interface/list_menu': mapped = `/api/v1/projects/${query.project_id || params.project_id || params.projectId || ''}/categories/menu`; break;
    case '/api/interface/list_cat':  mapped = `/api/v1/projects/${query.project_id || params.project_id || params.projectId || ''}/categories`; break;
    case '/api/interface/add_cat':   mapped = `/api/v1/projects/${(data && (data.project_id || data.projectId)) || ''}/categories`; break;
    case '/api/interface/up_cat':    mapped = `/api/v1/projects/${(data && (data.project_id || data.projectId)) || ''}/categories/${(data && (data.catid || data.cat_id)) || ''}`; result.method = 'PUT'; break;
    case '/api/interface/del_cat':   mapped = `/api/v1/projects/${(data && (data.project_id || data.projectId)) || ''}/categories/${(data && (data.catid || data.cat_id)) || ''}`; result.method = 'DELETE'; break;

    // log
    case '/api/log/list':         mapped = '/api/v1/logs'; break;
    case '/api/log/list_by_update': mapped = '/api/v1/logs'; break;

    // follow
    case '/api/follow/list':      mapped = '/api/v1/users/me/follows'; break;
    case '/api/follow/add':       mapped = `/api/v1/users/me/follows/${(data && data.projectid) || (data && data.project_id) || ''}`; break;
    case '/api/follow/del':       mapped = `/api/v1/users/me/follows/${(data && data.projectid) || (data && data.project_id) || ''}`; result.method = 'DELETE'; break;

    // collection（测试集合）。后端：/api/v1/collections、/api/v1/cases
    case '/api/col/list':      mapped = '/api/v1/collections'; newParams.projectId = newParams.projectId || query.project_id || params.project_id || (data && data.project_id); break;
    case '/api/col/add_col':   mapped = '/api/v1/collections'; break;
    case '/api/col/del_col':   mapped = `/api/v1/collections/${(data && data.col_id) || query.id || params.id || ''}`; result.method = 'DELETE'; break;
    case '/api/col/case_list': mapped = `/api/v1/collections/${(data && data.col_id) || query.id || params.id || ''}/cases`; break;
    case '/api/col/add_case':  mapped = '/api/v1/cases'; break;
    case '/api/col/case':      mapped = `/api/v1/cases/${(data && data.caseid) || query.id || params.id || ''}`; break;
    case '/api/col/del_case':  mapped = `/api/v1/cases/${(data && data.caseid) || query.id || params.id || ''}`; result.method = 'DELETE'; break;
    // group add（新建分组）
    case '/api/group/add':     mapped = '/api/v1/groups'; break;
    // project token
    case '/api/project/token':       mapped = `/api/v1/projects/${query.id || query.project_id || params.id || params.project_id || (data && data.id) || ''}/token`; break;
    case '/api/project/update_token': mapped = `/api/v1/projects/${query.id || query.project_id || params.id || params.project_id || (data && data.id) || ''}/token/regenerate`; break;
    // interface getCatMenu（数据导入用）
    case '/api/interface/getCatMenu': mapped = `/api/v1/projects/${query.project_id || params.project_id || params.projectId || ''}/categories/menu`; break;
    // project env（环境配置）
    case '/api/project/up_env':  mapped = `/api/v1/projects/${(data && data.id) || query.id || params.id || ''}/env`; result.method = 'PUT'; break;
    case '/api/project/get_env': mapped = `/api/v1/projects/${query.project_id || params.project_id || (data && data.id) || ''}/env`; break;
    // search（全局搜索 / 用户搜索）
    case '/api/project/search': mapped = '/api/v1/search'; break;
    case '/api/user/search':    mapped = '/api/v1/users/search'; break;
    // schema2json（运行页解析 json-schema）
    case '/api/interface/schema2json': mapped = '/api/v1/interfaces/schema2json'; break;
    // swagger url 导入代理
    case '/api/project/swagger_url': mapped = `/api/v1/projects/${query.id || query.project_id || params.project_id || (data && data.id) || ''}/import/swagger`; break;

    default:
      // 兜底：未实现接口保留原样（后端会 404）
      mapped = base;
  }

  // 移除已被 path 参数消费的 query/params 字段（避免重复传）
  const remainingQuery = Object.assign({}, query);
  delete remainingQuery.id;
  delete remainingQuery.project_id;
  delete remainingQuery.group_id;
  Object.assign(newParams, remainingQuery);
  // params 里已被 path 消费的字段也清除
  delete newParams.id;
  delete newParams.project_id;
  delete newParams.group_id;

  result.url = mapped;
  result.params = newParams;
  return result;
}

function parseQuery(qs) {
  const out = {};
  if (!qs) return out;
  for (const pair of qs.split('&')) {
    if (!pair) continue;
    const [k, v] = pair.split('=');
    out[decodeURIComponent(k)] = v === undefined ? '' : decodeURIComponent(v);
  }
  return out;
}

// 响应拦截器：把后端 REST + Problem Details 重写为前端期望的 { errcode, errmsg, data }
// 关键 1：保留 axios response 外层结构（{data, status, ...}），只替换 resp.data，
//   这样 redux-promise 中间件赋给 action.payload 的仍是 axios response，
//   reducer 中 payload.data.data（Node 时代契约）能正确命中 body。
// 关键 2：错误（HTTP 4xx/5xx）也返回 resolved 的伪 response（而非 reject），
//   避免 redux-promise 把 reject 当 error action，reducer 访问 error.data.errcode 崩。
//   未登录统一映射 errcode=40011（与原 Node 版一致，messageMiddleware 不弹提示）。
api.interceptors.response.use(
  resp => {
    let body = resp.data;
    const origUrl = (resp.config && resp.config.__origUrl) || '';
    // 登录/注册响应适配：Java 返回 {token, expiresIn, user:{id,...}}，
    // 前端 reducer（user.js LOGIN）期望 data:{uid, username, role, type, study, ...}
    // 注意 origUrl 是重写前的原始路径（/api/user/login），不能用重写后的 /auth/login 判断
    if ((origUrl.includes('/user/login') && !origUrl.includes('login_by_ldap')) || origUrl.includes('/user/reg')) {
      const u = (body && body.user) || {};
      body = {
        token: body && body.token,
        expiresIn: body && body.expiresIn,
        uid: u.id,
        _id: u.id,
        username: u.username,
        email: u.email,
        role: u.role,
        type: u.type,
        study: u.study,
        add_time: u.addTime,
        up_time: u.upTime,
      };
    }
    // get_mygroup 期望单个分组对象，后端 /api/v1/groups 返回数组 → 取首元素
    if (origUrl.includes('/group/get_mygroup') && Array.isArray(body)) {
      body = body.length > 0 ? body[0] : {};
    }
    // project/list 期望 {list, total, userinfo}，后端 /api/v1/projects 返回数组 → 包装
    if (origUrl.includes('/project/list') && Array.isArray(body)) {
      body = { list: body, total: body.length, userinfo: {} };
    }
    // interface/list 期望 {list, count}，后端 /api/v1/interfaces 返回数组 → 包装
    if (origUrl.includes('/interface/list') && !origUrl.includes('list_cat') && !origUrl.includes('list_menu') && Array.isArray(body)) {
      body = { list: body, count: body.length };
    }
    // list_cat 期望 {list, count}，后端 categories 返回数组 → 包装
    if (origUrl.includes('/interface/list_cat') && Array.isArray(body)) {
      body = { list: body, count: body.length };
    }
    // follow/list 期望 {list}，后端 /api/v1/users/me/follows 返回数组 → 包装
    if (origUrl.includes('/follow/list') && Array.isArray(body)) {
      body = { list: body };
    }
    // col/list：保持数组（reducer/getList 直接用 data.data），并为每个集合补 caseList
    // （Java CollectionResponse 不含 caseList，前端 InterfaceColMenu 渲染依赖 col.caseList.map）
    if (origUrl.includes('/col/list') && Array.isArray(body)) {
      body = body.map(c => ({ ...c, caseList: c.caseList || [] }));
    }
    // project token：Java 返回 Token 对象 {id,projectId,token,...}，前端期望 token 字符串
    if ((origUrl.includes('/project/token') || origUrl.includes('/project/update_token')) && body && typeof body === 'object' && body.token) {
      body = body.token;
    }
    // group/list 期望数组（reducer 直接用），后端也是数组，无需处理
    // interface/list 期望数组，后端 /api/v1/interfaces 返回数组，无需处理
    resp.data = { errcode: 0, errmsg: '', data: remapLegacyId(body) };
    return resp;
  },
  err => {
    const resp = err.response || {};
    const body = resp.data || {};
    const status = resp.status || 500;
    const code = body.code;
    const errcode = code === 'AUTH_REQUIRED' || code === 'AUTH_TOKEN_INVALID' ? 40011 : status;
    const errmsg = body.title || body.detail || err.message || '请求失败';
    if (errcode !== 40011) {
      try { message.error(errmsg); } catch (e) { /* antd 未就绪时忽略 */ }
    }
    // 返回伪 response（resolved），结构同成功路径，让 redux-promise/reducer 统一处理
    return {
      data: { errcode, errmsg, data: null },
      status,
      statusText: resp.statusText || '',
      headers: resp.headers || {},
      config: err.config || {},
      request: err.request || {},
    };
  }
);

export default api;
