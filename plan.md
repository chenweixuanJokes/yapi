# YApi Pro 完整回归测试计划（Goal 驱动）

> 本文件按 **Claude Code `/goal` 机制**组织：`/goal` 让 Claude 跨轮次自主工作，每轮结束后由小快模型**只读对话记录**判断完成条件是否满足（不跑命令、不读文件）。因此本计划的「验收标准」一律写成**可证伪、可从对话输出验证**的终态（命令退出码 / grep 命中 / 文件存在 / 测试全绿），并给出一条可直接粘贴的 `/goal` 条件。

---

## 0. 背景

yapi-pro 正把后端从 **Node.js/Koa + MongoDB** 迁移到 **Java Spring Boot 4 + PostgreSQL**（`java/`）。前端 `client/` 通过 `client/application/api.js` 拦截器把老契约 `/api/xxx` 重写为 Java 新契约 `/api/v1/xxx`，但**适配未完成**（53 个未提交文件，部分接口未映射 → 404）。Java 后端核心流程已实现，部分功能未实现。

**目标**：用**纯浏览器 Playwright E2E（JS/TS 独立工程）完整模拟真实用户**，覆盖全部选定范围；前端漏映射的补上，后端未实现的全部实现；失败后自主定位修复并重验，直到全绿。

## 1. 可直接粘贴的 `/goal` 条件（≤4000 字符）

```
/goal 按项目根 plan.md 执行 YApi Pro 的完整 E2E 回归测试。完成判据（全部满足）：1) `npm run build-client` exit 0 且 client/dist/index.html 存在；2) `npx playwright test` 全量 exit 0，HTML 报告 playwright-report/index.html 生成；3) 连续运行两次 `npx playwright test` 均 exit 0（验证随机化数据不清库的幂等性）；4) `cd java && mvn -pl yapi-bootstrap test` exit 0；5) client/application/api.js 含 col→collections、token、getCatMenu、group/add 映射（grep 验证）；6) Java 后端新增端点存在并可工作：GET/PUT /api/v1/projects/{id}/env、GET /api/v1/search、GET /api/v1/users/search、swagger 导入代理、POST /api/v1/interfaces/schema2json；7) e2e/tests/ 下 auth/group/project/interface/cat/col/run/env/token/search/import/mock/follow/member 各 spec 全绿。约束：不修改 server/(Node 后端)与既有测试；Run 页用 mock window.crossRequest 不强求真实网络；红区只实现 env/search/import/schema2json 四类；每处改动可追溯到某条测试需求；测试失败先按 plan.md「失败修复闭环」分类再修，不绕过断言。每完成一个阶段先跑该阶段验证命令确认，再做下一阶段。or stop after 60 turns
```

## 2. 验收标准（Definition of Done）

> 以下均为**可从对话输出验证**的终态。Claude 执行时须实际运行命令并把退出码/输出贴入对话，供 `/goal` 评估器判定。

### 2.1 全局验收（全部满足才算完成）

- [ ] **前端可构建**：`npm run build-client` exit 0；`test -f client/dist/index.html` 为真。
- [ ] **E2E 工程就位**：`test -d e2e && test -f e2e/playwright.config.ts` 为真；`grep '@playwright/test' package.json` 命中；`test -f e2e/.auth/admin.json` 为真（登录态已存）。
- [ ] **服务可起**：global setup 执行后 `curl -s -o /dev/null -w '%{http_code}' http://localhost:3000/` 返回 200。
- [ ] **全量 E2E 绿**：`npx playwright test` exit 0；终端输出 "X passed, 0 failed"。
- [ ] **幂等可重复**：再跑一次 `npx playwright test` 仍 exit 0（验证「随机化不清库」策略）。
- [ ] **Java 回归绿**：`cd java && mvn -pl yapi-bootstrap test` exit 0。
- [ ] **诊断证据齐**：`test -f playwright-report/index.html` 为真；失败用例（若有）含 trace/video/screenshot（配置项生效即可，全绿时无失败产物）。

### 2.2 黄区适配验收（前端 api.js 补映射）

- [ ] `grep -n "collections" client/application/api.js` 命中（col→collections 映射）。
- [ ] `grep -n "categories/menu" client/application/api.js` 命中（getCatMenu 映射）。
- [ ] `grep -nE "/token" client/application/api.js` 命中（token 映射）。
- [ ] `grep -n "groups" client/application/api.js` 含 group/add → POST /api/v1/groups。
- [ ] `e2e/tests/col.spec.ts`、`token.spec.ts` 全绿。

### 2.3 红区后端实现验收（Java 新增接口）

- [ ] **Env**：`grep -rn "env" java/yapi-web/src/main/java/dev/yapi/web/project/ProjectController.java` 含 `GET/PUT /{id}/env`；`PUT /api/v1/projects/{id}/env` 写入后 `GET` 能读回（env.spec 绿）。
- [ ] **Search**：`grep -rn "/api/v1/search\|/api/v1/users/search" java/yapi-web` 命中；search.spec 绿（搜自己创建的项目/接口/用户命中）。
- [ ] **Import**：swagger 导入代理端点存在；`e2e/tests/import.spec.ts` 绿（上传 swagger JSON 后接口被批量创建）。
- [ ] **schema2json + Run**：`grep -rn "schema2json" java/yapi-web` 命中；`e2e/tests/run.spec.ts` 绿（mock `window.crossRequest` 后运行页渲染响应 + 保存为用例）。

### 2.4 绿区回归验收（迁移未破坏已就绪功能）

- [ ] `e2e/tests/` 下 auth/group/project/interface/cat/mock/follow/member/log 各 spec 全绿。

## 3. 约束与范围（Out-of-scope）

- **不修改** `server/`（Node 后端）、既有 `test/`（ava）、既有 Java 测试；只新增。
- **Run 运行**用 `page.addInitScript` 注入 mock `window.crossRequest`，不强求真实网络/cross-request 扩展。
- **红区只实现** env / search / import(swagger_url 代理) / schema2json 四类，不扩展到其他后端缺口。
- 数据隔离用**随机化不清库**：每用例随机后缀数据，靠唯一名称找回；不重建 DB。
- 每处改动可追溯到某条测试需求（surgical changes），不顺手重构无关代码。
- 测试失败**不绕过断言、不删用例、不 skip 敷衍**——按「失败修复闭环」分类后修复。

## 4. 失败修复闭环（Claude 自主执行时遵循）

| 失败根因 | 修复动作 |
|---|---|
| (a) 测试缺陷（选择器/时序/数据假设） | 改测试代码 |
| (b) 前端适配缺口（api.js 漏映射 → 404） | 补 `client/application/api.js` rewriteUrl |
| (c) 后端 bug（已实现接口行为错） | 按 Java 架构模板修，最小改动 |
| (d) 后端 feature gap（红区未实现） | 按 7 文件模板实现 Java 接口 |

修后重跑该 spec 直到绿，再进下一项。

## 5. 执行计划（Tasks）

### P0 工程骨架 + 环境 + 冒烟
- 根 `package.json` 加 `@playwright/test`（devDeps）与 `"e2e": "playwright test"`；`npm install` + `npx playwright install chromium`。
- 建 `e2e/`（`playwright.config.ts`、`global-setup.ts`、`global-teardown.ts`、`support/`、`pages/`、`tests/`、`tsconfig.json`）。
- `playwright.config.ts`：`baseURL=http://localhost:3000`、`globalSetup/Teardown`、`trace:'on-first-retry'`、`video:'retain-on-failure'`、`screenshot:'only-on-failure'`、`reporter:[['html']]`。
- `global-setup.ts`：①`npm run build-client` ②`bash java/infra/pg/start-pg.sh` ③以 env（`YAPI_ADMIN_ACCOUNT=admin@admin.com`、`YAPI_ADMIN_PASSWORD=ymfe.org`、`YAPI_INSTALLED=true`）后台起 `java/yapi-bootstrap/target/yapi-bootstrap-1.0.0-SNAPSHOT.jar` ④轮询 `GET /` 至 200 ⑤`POST /api/v1/auth/register` 注册第二账号 ⑥admin 登录存 `storageState`→`e2e/.auth/admin.json`。
- `LoginPage.ts` + `auth.spec.ts`（登录成功跳 `/group`、错密码 401）；`smoke.spec.ts`（`#yapi` 挂载、antd 渲染、console 无致命错误）。
- **阶段验证**：`npx playwright test smoke auth` 全绿。

### P1 绿区 E2E（已就绪功能）
- API 映射现状见 `client/application/api.js`。覆盖：auth、group（列表/设置/成员）、project（CRUD+成员权限，admin+第二账号联动）、interface+cat（CRUD+查看 L2 字段比对）、follow、log、mock（建 JSON Schema 接口 → `page.request.get('/mock/{pid}{basepath}{path}')` 返回 mock）。
- POM：`GroupPage/ProjectPage/InterfacePage/MockPage/FollowPage`。
- **阶段验证**：绿区 spec 全绿（暴露的真实迁移 bug 按(c)修 Java）。

### P2 黄区前端适配补全
- 补 `client/application/api.js` `rewriteUrl`：

| 老路径 | 新路径 | 后端已有 |
|---|---|---|
| `/api/col/add_col,list,del_col,up_col` | `/api/v1/collections` 系列 | CollectionController |
| `/api/col/case,case_list,add_case,del_case` | `/api/v1/cases` 系列 | CollectionController |
| `/api/project/token,update_token` | `/api/v1/projects/{pid}/token[/regenerate]` | TokenController |
| `/api/interface/getCatMenu` | `/api/v1/projects/{pid}/categories/menu` | InterfaceCatController |
| `/api/group/add` | `POST /api/v1/groups` | GroupController |

- ID/字段蛇形驼峰差异由 `client/application/idRemap.js` 响应层补齐（补 `_id`/`id`、snake_case 别名），映射时对齐其规则。
- 新增 `col.spec.ts`（建集合→导入接口→建用例→列表→删）、`token.spec.ts`、group 新建闭环。
- **阶段验证**：补映射后黄区 spec 全绿（先确认 404 根因→补→重验）。

### P3 红区后端实现（TDD：先写会失败的 spec → 实现 → 重验）
遵循 Java 架构模板：`Controller(web)`→`Service(application,@Transactional,首参 long uid)`→`Repository(domain)`→`JdbcRepository(infrastructure,JdbcTemplate+?::jsonb+Jackson)`；DTO 用 `yapi-api/.../XxxApi.java` record（`@JsonAlias`）；错误抛 `dev.yapi.domain.common.*Exception`；认证 `CurrentUser.requireUid()`；JSONB `?::jsonb`+`JsonNode.toString()`/`M.readTree()`；迁移 `V{n}__desc.sql` 用 `IF NOT EXISTS`。

- **P3-1 Env（低）**：`ProjectApi.EnvSaveRequest`（`EnvEntry` 已存在）、`ProjectRepository.updateEnv`、`ProjectService.saveEnv`、`JdbcProjectRepository.updateEnv`、`ProjectController` 增 `PUT/GET /{id}/env`。无需 Flyway（字段已存在）。前端映射 `/api/project/up_env|get_env`→新端点。`env.spec.ts`。
- **P3-2 Search（低）**：`SearchController` 增 `GET /api/v1/search?q=`（搜 projects/groups/interfaces 各 limit 10，复用 `ProjectRepository.searchByKeyword`）、`GET /api/v1/users/search?q=`。前端映射 `/api/project/search`、`/api/user/search`。`search.spec.ts`。
- **P3-3 Import（中）**：`ImportController`（或复用 OpenApiController）增 swagger 代理端点（服务端拉远程 swagger JSON 返回；文件解析在前端无需后端）。前端映射 `/api/project/swagger_url`。`import.spec.ts`（备本地 swagger JSON→上传→断言批量建接口）。
- **P3-4 schema2json + Run（中）**：`InterfaceController` 增 `POST /api/v1/interfaces/schema2json`（json-schema→JSON）。前端映射。`run.spec.ts`（`page.addInitScript` 注入 mock `window.crossRequest`→运行页渲染 stub 响应→保存为用例→集合出现）。
- **阶段验证**：每子项 spec 绿 + `cd java && mvn -pl yapi-bootstrap test` 绿 + `npm run build-client` 绿。

### P4 全量回归 + 自主修复闭环
- `npx playwright test` 全量；失败逐一按「失败修复闭环」修到全绿。
- 连跑 2 次验幂等。
- 产出：HTML 报告 + 失败根因汇总 + 修复清单（区分前端适配/后端 bug/后端新增）。
- **阶段验证**：见「2.1 全局验收」。

## 6. 关键技术事实

| 维度 | 值 |
|---|---|
| baseURL | `http://localhost:3000`（Java `SpaController` forward `client/dist/index.html`，同源） |
| Java jar | `java/yapi-bootstrap/target/yapi-bootstrap-1.0.0-SNAPSHOT.jar` |
| PG | `java/infra/pg/start-pg.sh`（容器 yapi-pg，端口 15433，yapi/yapi/yapi） |
| admin | `admin@admin.com` / `ymfe.org`（env 可覆盖） |
| 鉴权 | `localStorage.token`+`Authorization: Bearer`；登录跳 `/group` |
| Run 机制 | 浏览器 `cross-request` 扩展直发，不经后端；E2E 需 mock |
| Import 机制 | 文件解析在前端（FileReader+插件）；后端只需 swagger_url 代理+复用 `interface/add` |
| 现有 Java E2E | `java/.../bootstrap/e2e/*E2ETest.java`（API 级为主+1 个 UI 冒烟，可借鉴模式） |

## 7. 预检与验证命令清单

```bash
# 前端最新
npm run build-client && test -f client/dist/index.html
# 全量 E2E（global setup 自动 build/pg/jar）
npm run e2e              # = npx playwright test
# 幂等二次验证
npm run e2e
# 后端回归
cd java && mvn -pl yapi-bootstrap test
# 黄区映射核对
grep -nE "collections|categories/menu|/token" client/application/api.js
# 红区端点核对
grep -rn "schema2json\|/api/v1/search\|/users/search" java/yapi-web
# 报告
npx playwright show-report
```

## 8. 执行顺序与停止条件

按 P0→P1→P2→P3→P4 顺序，每阶段先跑该阶段验证命令确认绿，再进下一阶段。当「2.1 全局验收」全部满足即完成；或在 60 轮内无法达成则停止并汇报阻塞点。
