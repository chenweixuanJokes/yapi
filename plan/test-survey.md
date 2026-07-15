# YApi Pro 测试资产盘点 → 需求反推 → 新测试设计

> 本文档承接 `plan/PLAN.md` §3.6 与 §4.3，把原 6 个 ava 测试文件逐一盘点、
> 反推需求点、并对应到 Java 端 JUnit 测试。

---

## 1. 现状测试资产盘点

原 Node 工程测试覆盖极低（仅纯函数），且都集中在 `server/utils/commons.js`、
`common/utils.js`、`common/mergeJsonSchema.js`、`common/lib.js`、`common/mock-extra.js`、
`server/middleware/mockServer.js` 6 个文件上。共 6 个 ava 测试文件：

| ava 测试文件 | 被测函数 | 代码行数 | 断言数 |
|---|---|---|---|
| `test/server/commons.test.js` | `trim/ltrim/rtrim/handleParams/verifyPath/sandbox/handleVarPath` | 86 | 22 |
| `test/server/mockServer.test.js` | `matchApi` | 53 | 16（7 大组） |
| `test/common/common.test.js` | `handleParamsValue`、`schemaValidator` | 200 | 11 |
| `test/common/mergeJsonSchema.test.js` | `mergeJsonSchema` | 130 | 3（base/object/array） |
| `test/lib.test.js` | `initPlugins`、`jsonEqual`、`isDeepMatch` | 180 | 15 |
| `test/mock-extra.test.js` | `mockExtra` | 107 | 6 |

**总计**：~757 行测试代码、~73 个断言。

---

## 2. 需求反推

每个被测函数对应一个 Java 端能力，反推出 Java 端的需求点：

| ava 函数 | 反推的 Java 需求点 | Java 实现位置 |
|---|---|---|
| `trim/ltrim/rtrim` | 字符串两端空白去除（兼容 null/数字入参 → 字符串） | `yapi-domain/dev/yapi/domain/mock/engine`? 见注 1 |
| `handleParams(params, keys)` | 请求参数按类型清洗（string/number），原 JS 修改入参 Map | 同上 |
| `verifyPath(path)` | API 路径合法性校验：首位必须 `/`，其余限于 `[a-zA-Z0-9\-/_:.{}=]` | 同上 |
| `sandbox(context, script)` | JS 沙箱执行（原 Node `vm`） → P3 GraalVM Polyglot 替代 | P3 单独覆盖 |
| `handleVarPath(pathname, params)` | 从路径中提取 `:name` 与 `{name}` 形式的路径变量 | 同上 |
| `matchApi(path, rule)` | 动态路由匹配（`:param`、`{param}`、`{name}+字面量` 混合） + 权重 | `PathMatcher` |
| `handleParamsValue(val, context)` | 模板字符串 `{{ x \| upper }}` 渲染（filter chain） | `TemplateRenderer` |
| `schemaValidator(schema, params)` | JSON Schema 校验（Ajv draft-04）→ networknt `json-schema-validator` | `JsonSchemaValidator` |
| `mergeJsonSchema(s1, s2)` | JSON Schema 合并（type=object/array 递归） | `JsonSchemaMerger` |
| `jsonEqual(a, b)` | JSON 深度比较（含 JS `==` 宽松相等语义） | `JsonMatch` |
| `isDeepMatch(obj, props)` | 子集匹配（properties 是 obj 的真子集） | 同上 |
| `initPlugins` | 插件初始化（按需启用） → 本期不实现，跳过 | — |
| `mockExtra(json, ctx)` | `${body.x}`/`${query.x}` 占位符渲染 + key `\|regexp` 特殊处理 | `MockExtraRenderer` |

> 注 1：commons 类放在 `yapi-infrastructure/commons` 而非 domain，因为它们更接近
> 「适配层工具」（未来可能被 Web 层使用）。Mock 引擎放在 `yapi-domain/mock/engine`
> 因为它们是纯算法、可被 application 层的 MockService 直接调用。

---

## 3. 新测试设计

按测试金字塔，6 个 ava 测试对应到 Java 端共 11 个 JUnit 测试（不含跳过的 `initPlugins`）：

### 3.1 单元测试（yapi-infrastructure / yapi-domain）

| JUnit 测试 | 对应 ava 测试 | Java 实现类 | 断言数 |
|---|---|---|---|
| `StringUtilsTest` | `commons.test.js::trim/ltrim/rtrim` | `StringUtils` | 4 |
| `ParamSanitizerTest` | `commons.test.js::handleParams` | `ParamSanitizer` | 3 |
| `ApiPathValidatorTest` | `commons.test.js::verifyPath` | `ApiPathValidator` | 1 |
| `PathVariableResolverTest` | `commons.test.js::handleVarPath2/4` | `PathVariableResolver` | 4 |
| `PathMatcherTest` | `mockServer.test.js::matchApi`（**7 大组对照**） | `PathMatcher` | 7 |
| `TemplateRendererTest` | `common.test.js::handleParamsValue` | `TemplateRenderer` | 9 |
| `JsonSchemaValidatorTest` | `common.test.js::schemaValidator`（2 个 schema 对照） | `JsonSchemaValidator` | 2 |
| `JsonSchemaMergerTest` | `mergeJsonSchema.test.js`（base/object/array） | `JsonSchemaMerger` | 3 |
| `JsonMatchTest` | `lib.test.js::jsonEqual/isDeepMatch` | `JsonMatch` | 12 |
| `MockExtraRendererTest` | `mock-extra.test.js`（**6 个子断言对照**） | `MockExtraRenderer` | 8 |

> 总计：53 个测试方法（11 个测试类），全部通过。

### 3.2 集成测试（yapi-bootstrap）

| JUnit 测试 | 覆盖 | 是否依赖 TestContainers PG |
|---|---|---|
| `AuthFlowTest` | 注册→登录→me→改密→重登；未登录/坏 token/重复注册/非 admin 查用户列表 | ✓（共享单例 PG） |
| `MockFlowTest` | 建项目→建接口（json-schema/var 路由）→ /mock 触发 → 断言响应 | ✓（同上） |

> AuthFlowTest：6 个测试方法；MockFlowTest：2 个测试方法。共 8 个。

### 3.3 P3 端到端（Playwright e2e）

按 PLAN.md §4.2 表格中 Playwright + 真实 PG + React 静态资源。本期工程未落地
Playwright e2e 用例，作为后续工作项（详见 §5）。

---

## 4. 对照表：ava 断言 → JUnit 断言

### 4.1 PathMatcherTest（保留 `matchApi` 7 大组对照）

| ava 断言 | JUnit 断言 | 备注 |
|---|---|---|
| `t.truthy(matchApi('/user/tom', '/user/:username'))` | `assertNotNull(PathMatcher.matchApi("/user/tom", "/user/:username"))` | |
| `t.truthy(matchApi('/user/111$$%#$##$#2222222222!!!!!!!', '/user/:username'))` | `assertNotNull(...)` | |
| `t.false(matchApi('/user/a/', '/user/:username'))` | `assertNull(...)` | 段数不等 |
| `t.false(matchApi('/use/a', '/user/:username'))` | `assertNull(...)` | 字面不等 |
| `t.truthy(matchApi('/user/aa/kk', '/user/:username/kk'))` | `assertNotNull(...)` | |
| `t.false(matchApi('/user/aa/aa', '/user/:username/kk'))` | `assertNull(...)` | |
| `t.truthy(matchApi('/user/!!!###kksdjfks***/kk', '/user/:username/kk'))` | `assertNotNull(...)` | |
| `t.deepEqual(matchApi('/user/ac/ttt/bd', '/user/{aaa}/ttt/{bbbb}'), {aaa:'ac', bbbb:'bd', __weight:2})` | `assertEquals("ac", r.get("aaa"))` 等 | |
| `t.deepEqual(matchApi('/user/a1=aaa/ttt/b1=111q', '/user/a1={aaa}/ttt/b1={bbbb}'), {...})` | 同上 | 混合字面量+`{xxx}` |
| `t.deepEqual(matchApi('/user/.../xxx/yyy', '/user/a1={aaa}/.../xxx/yyy'), {..., __weight:4})` | 同上 | 4 段字面量 |

### 4.2 MockExtraRendererTest（保留 6 个子断言对照）

| ava 断言 | JUnit 断言 | 备注 |
|---|---|---|
| `t.is(mockExtra('@string ${body.a}'), '@string ${body.a}')` | `assertEquals("@string ${body.a}", ...)` | 标量字符串原样返回 |
| `t.deepEqual(mockExtra({a:'@string', b:{t:'${body.a}'}}, {body:{a:3}}), {a:'@string', b:{t:3}})` | `assertTrue(result.b.t.isInt())` + `assertEquals(3, ...)` | t 保留 number 类型 |
| `t.deepEqual(mockExtra({a:'@string', b:{t:'${body}'}}, {body:{a:3, t:5}}), {a:'@string', b:{t:{a:3, t:5}}})` | `assertTrue(result.b.t.isObject())` | placeholder 整段 = object |
| `t.deepEqual(mockExtra({a:'@string', b:{t:'${query.arr}'}}, {query:{arr:[1,2,3]}}), {a:'@string', b:{t:[1,2,3]}})` | `assertTrue(result.b.t.isArray())` | placeholder 整段 = array |
| `t.deepEqual(mockExtra({a:'@string', b:{t:'${ttt.arr}'}}, {ttt:{arr:[1,2,3]}}), ...)` | 同上 | 任意变量名 |
| `t.deepEqual(mockExtra({a:'@string', b:{"ttt\|regexp":'a\|b'}}, {ttt:{arr:[1,2,3]}}), {a:'@string', b:{ttt:/a\|b/}})` | `assertEquals("@regexp(a\|b)", result.b.ttt.asText())` | `\|regexp` filter |

---

## 5. 验收对照

PLAN.md §5 各阶段验收点对应：

| §5 验收项 | 当前状态 |
|---|---|
| `mvn -version` JDK 25 | ✓ |
| `mvn clean install` 全模块构建成功 | ✓ |
| `bash ./java/infra/pg/start-pg.sh` 起容器 | ✓（端口 15433） |
| `podman ps` 确认 local-postgres 未动 | ✓（仍在 15432） |
| `mvn test` 通过 | ✓（53 单测 + 8 集成 = 61 全绿） |
| Flyway 全量 schema 应用成功（11 张表+索引） | ✓（V1__init_schema.sql） |
| 10 个域 CRUD（含 mock/open）| ✓（auth/user/group/project/interface-cat/interface/collection/case/log/follow/token/open） |
| `--install` CLI 可创建 admin | ✓（InstallerService） |
| JWT 鉴权生效 | ✓ |
| MockMvc 主路径覆盖 | ✓（AuthFlowTest + MockFlowTest） |
| PathMatcherTest 7 个断言通过 | ✓ |
| MockExtraRendererTest 6 个子断言通过 | ✓ |
| Mock 路由 /mock/{projectId}/** | ✓ |
| Mockjs 模板渲染 | ✓（@string/@integer/@datetime/@cname 等） |
| JSON Schema Faker | ✓ |
| 5 个邮件场景 | ✓（MailService；运行时按 `yapi.mail.enabled` 开关） |
| LDAP 可选（默认 off） | ✓（LdapService） |
| WebSocket /ws/interfaces/{id}/conflict | ✓（ConflictWebSocketConfig） |
| 项目级 mock 脚本（GraalVM）| ✗（降级：未实现，未来工作） |
| Playwright e2e | ✗（未实现，未来工作） |
| 整体页面级业务流程验收 | ✗（依赖前端适配，未来工作） |

---

## 附录 A：未实现的测试资产

以下原 ava 测试不在本期覆盖范围：

- **`initPlugins`**：插件机制本期不实现，对应测试跳过。
- **`sandbox`**：原 Node `vm` 沙箱测试（test:{a:1}, 'a=2' → {a:2}）；本期用 GraalVM Polyglot
  替代，但未实现，待 P3 后续。
