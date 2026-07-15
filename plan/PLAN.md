# YApi Pro 后端 Java 化迁移计划

> 本计划描述「做什么、怎么做、怎么验」，落地代码全部在 `./java/` 子目录下（与原 Node 工程 `./server/`、`./client/` 平级共存，不互相污染）。原 Node 工程作为「需求反推」的事实来源保留不动。

---

## 0. 上下文（Context）

`yapi-pro` 是 YApi 的开源研究副本，当前技术栈：

- 后端：Node.js + Koa 2（`server/`，约 12k LOC）
- 前端：React 16 + antd 3 + Redux + axios（`client/`，本期不动）
- 数据层：MongoDB（Mongoose）
- 插件：`exts/` 下 12 个（本期不动）

源码侧测试覆盖极低：仅 6 个 ava 测试文件共 ~1037 行（`test/lib.test.js`、`test/mock-extra.test.js`、`test/common/common.test.js`、`test/common/mergeJsonSchema.test.js`、`test/server/commons.test.js`、`test/server/mockServer.test.js`），覆盖纯函数工具。

**本次要做的事**：在 `./java/` 子目录下，用 **Java（JDK 25）+ Spring Boot 4 + PostgreSQL + MyBatis（原生，不用 MyBatis-Plus）** 重新实现后端与数据层。前端保持原样但需配合新 RESTful API 做少量适配。`exts/` 下 12 个插件 **本期不迁**，但除插件外的所有原生功能（用户/分组/项目/接口/分类/用例集合/日志/关注/Token/开放接口/Mock 服务/WebSocket/邮件/LDAP/安装向导）**全部要实现**。

**目标产出**：
1. 一份可直接执行的 Maven 多模块工程骨架（`./java/`）
2. 一套分层完整的测试体系（Unit + MockMvc + TestContainers PG + Playwright e2e）
3. 一份「现状测试资产盘点 → 需求反推 → 新测试设计」的方法学落地
4. 一份 PG 容器起停脚本（`./java/infra/pg/`，基于本地已有镜像，独立端口/卷/容器，**不动 `local-postgres`**）

---

## 1. 背景

### 1.1 现状盘点（事实清单，来自源码）

| 维度 | 现状 |
|---|---|
| 后端框架 | Koa 2.0 + koa-router + koa-body + koa-websocket |
| 数据层 | MongoDB + Mongoose 5.7 + mongoose-auto-increment（步长随机 1-10） |
| 鉴权 | JWT（用用户 `passsalt` 作密钥）+ httpOnly Cookie；Open API 用 AES192 加密的 `uid\|projectToken` |
| 路由总量 | 10 个 controller，共 ~101 个 action（user 13 / group 9 / project 16 / interface 17 / log 2 / follow 3 / col 14 / test 11 / open 3 + base） |
| Mock 引擎 | `server/middleware/mockServer.js`：`mockjs` + `json-schema-faker` + `${body.x}`/`${query.x}` 占位符（`common/mock-extra.js`）；可选项目级 `project_mock_script`（Node `vm` 沙箱，3 秒超时） |
| WebSocket | 单一接口 `/api/interface/solve_conflict`，用于「编辑冲突解决」锁通知 |
| 邮件 | nodemailer，5 个触发场景（注册、第三方登录、接口更新、自动化测试失败、通用项目通知） |
| LDAP | `ldapjs`，配置项 `server/baseDn/bindPassword/searchDn/searchStandard`，可选 |
| 安装向导 | `server/install.js`：创建 admin 账号（密码硬编码 `yapi.pro`）+ 建索引 + 写 `init.lock` |
| 配置加载 | `config.json` → `yapi.WEBCONFIG`（全局对象 `yapi`，挂 commons/db/mail/getInst 等） |
| 字段命名 | snake_case（如 `add_time`、`req_body_type`、`res_body_is_json_schema`） |
| 响应格式 | `{ errcode: 0, errmsg: '...', data: {...} }`（`errcode===0` 为成功，`40011`=未登录） |
| 现有测试 | 6 个 ava 文件，覆盖 `trim/handleParams/verifyPath/sandbox/matchApi/mockExtra/jsonEqual/isDeepMatch/initPlugins/schemaValidator/mergeJsonSchema/handleParamsValue` 12 个工具函数 |

### 1.2 迁移的动因

- **学习/研究性质**（仓库在 `08-开源研究/`）：用现代化 Java 栈重写一份中等复杂度的真实项目
- **替换数据层**：MongoDB → PostgreSQL，利用 JSONB 兼顾 Mongoose 的 document 模型 + 关系查询能力
- **建立分层测试体系**：现有项目测试覆盖率不足，借重写机会建立从单测到 e2e 的完整金字塔

### 1.3 范围边界

| 在范围内 | 不在范围内 |
|---|---|
| 后端全部 10 controller 的功能（除插件专属路径） | `exts/` 12 个插件（advanced-mock / swagger-* / test / statistics / wiki / gen-services / import-* / export-*） |
| 基础 Mock 服务（`/mock/{projectId}/{path}` 路由） | Mock 中的「项目级 mock 脚本」可选项 → 用 GraalVM Polyglot 替代（列为 P3，验证不通过则禁用） |
| WebSocket 编辑冲突通知 | 自动化测试执行引擎（属 `yapi-plugin-test` 插件） |
| 安装向导（首装 admin） | 历史 MongoDB 数据迁移（空库起步） |
| 邮件、LDAP、Token、关注 | 前端代码改动（仅 API 路径/字段适配） |

---

## 2. 技术方案

### 2.1 技术栈锁定

| 维度 | 选型 | 理由 |
|---|---|---|
| JDK | **JDK 25 LTS**（2025-09 GA） | 用户指定，最新稳定 LTS |
| 框架 | **Spring Boot 4.0.x**（2025-11 GA，最低要求 JDK 17） | 用户指定 |
| 构建 | **Maven 多模块**（不用 Gradle） | 约定优于配置，多模块管理清晰 |
| ORM | **MyBatis-Spring 3.x + 原生 mapper XML**（**不用 MyBatis-Plus**） | 用户明确要求；保留手写 SQL 的可控性，配合 JSONB 类型处理器 |
| 数据库 | **PostgreSQL 18**（本地镜像 `docker.io/library/postgres:latest`） | 用户指定用本地已有镜像；本地已有 PG 18.3 镜像 |
| 数据库迁移 | **Flyway** | SQL-first，版本化 schema，与 MyBatis 不冲突 |
| 鉴权 | **Spring Security 6 + jjwt** | JWT 无状态；LDAP 通过 `spring-security-ldap` 可选引入 |
| JSON | **Jackson + `JsonNode`**；JSONB 用 `JacksonTypeHandler` | 处理 YApi 的嵌套 JSON Schema |
| 校验 | **Jakarta Validation（`@Valid` + Bean Validation API）** | 替代原 Ajv schemaMap |
| Mock 引擎 | **自研轻量 mock：`json-schema-faker` 等价物（用 `json-schema-validator` + 自定义生成器）+ Mockjs 模板的 Java 端口** | 见 §2.5 |
| 脚本沙箱（项目级 mock） | **GraalVM Polyglot（JS 语系）+ 资源/时间限制** | 替代 Node `vm`；列为 P3 可选，验证不通过则禁用 |
| WebSocket | **Spring WebSocket + STOMP**（轻量，不引消息中间件） | 仅 1 个 endpoint，纯内存广播 |
| 邮件 | **Spring Boot Starter Mail**（JavaMail） | 替代 nodemailer |
| HTTP 客户端 | **Java 11+ HttpClient** | 替代 axios/request |
| 日志 | **SLF4J + Logback** | Spring Boot 默认 |
| API 文档 | **springdoc-openapi**（适配 Spring Boot 4 的版本） | 顺带产出 OpenAPI 3 描述 |

### 2.2 工程结构（`./java/`，Maven 多模块 + DDD 分层）

```
./java/                                    # 与 ./server/、./client/ 平级，原 Node 工程不动
├── pom.xml                                # parent：dependencyManagement、JDK 25、SB 4 BOM
├── yapi-api/                              # 对外契约：DTO（请求/响应）、错误码枚举、OpenAPI 注解
├── yapi-domain/                           # 领域层：实体（PO/VO 接口）、领域服务接口、领域异常
├── yapi-application/                      # 应用层：用例（UseCase）、事务边界、端口接口（Port）
├── yapi-infrastructure/                   # 基础设施层
│   ├── persistence/                       #   MyBatis 接口、mapper XML、TypeHandler（JSONB）
│   ├── security/                          #   Spring Security 配置、JWT filter、LDAP 适配器
│   ├── mail/                              #   JavaMail 实现
│   ├── mock/                              #   Mock 引擎实现（json-schema-faker 等）
│   └── ws/                                #   WebSocket 实现
├── yapi-web/                              # Web 层：Controller、全局异常处理、拦截器
├── yapi-bootstrap/                        # 启动模块：main 类、application.yml、Flyway SQL
├── infra/
│   └── pg/                                # PG 容器脚本（独立端口/卷，不动 local-postgres）
└── README.md
```

> 模块依赖方向：`web → application → domain ← infrastructure`，`infrastructure` 依赖 `domain` 实现 Port 接口（依赖倒置）。`bootstrap` 聚合所有模块。

### 2.3 RESTful API 重新设计（不兼容老契约）

**老契约**：`POST /api/user/login`、`GET /api/interface/get?id=1`、统一响应 `{ errcode, errmsg, data }`、字段全 snake_case。

**新契约（示例）**：

| 资源 | 方法 | 路径 | 备注 |
|---|---|---|---|
| 用户登录 | POST | `/api/v1/auth/login` | body: `{email, password}`；返回 JWT |
| 当前用户 | GET | `/api/v1/users/me` | |
| 用户列表 | GET | `/api/v1/users?keyword=&page=&size=` | |
| 分组 | GET/POST/PUT/DELETE | `/api/v1/groups/{id}` | 成员关系：`/groups/{id}/members` |
| 项目 | GET/POST/PUT/DELETE | `/api/v1/projects/{id}` | 含 `env`、`tag`、`token` 子资源 |
| 接口分类 | GET/POST/PUT/DELETE | `/api/v1/projects/{pid}/categories` | |
| 接口 | GET/POST/PUT/DELETE | `/api/v1/interfaces/{id}` | 查询：`?projectId=&catId=&page=&size=` |
| 测试集合 | GET/POST/PUT/DELETE | `/api/v1/collections/{id}` + `/cases/{id}` | |
| 日志 | GET | `/api/v1/logs?type=&typeId=&page=` | |
| 关注 | GET/POST/DELETE | `/api/v1/users/me/follows/{projectId}` | |
| Token（Open API） | GET/POST | `/api/v1/projects/{pid}/token` | |
| 开放接口 | GET/POST | `/api/v1/open/projects/{pid}/interfaces`、`/run-tests` | 用 token 鉴权 |
| Mock | ANY | `/mock/{projectId}/**` | 见 §2.5 |
| WebSocket | WS | `/ws/interfaces/{id}/conflict` | 见 §2.6 |

**统一响应格式（重新设计）**：
- 成功：直接返回资源 JSON（HTTP 200/201），无外层包装
- 失败：HTTP 4xx/5xx + 标准 `Problem Details (RFC 9457)` body：`{ type, title, status, detail, instance, code }`，其中 `code` 是业务错误码字符串（如 `AUTH_REQUIRED`、`NOT_FOUND`、`VALIDATION_FAILED`）

**字段命名**：后端 DTO 一律 **camelCase**（Jackson 默认）。前端在 axios 响应拦截器或 reducer 模块中做一次 snake_case→camelCase 适配；本期前端适配工作算入计划但工作量小（统一拦截器即可）。

### 2.4 PG Schema 设计原则

**原则**：
- **元数据**（user、group、project、interface、interface_cat、interface_col、interface_case、follow、log、token、avatar）范式化为关系表
- **嵌套结构**（`members`、`env`、`tag`、`req_query`、`req_headers`、`req_params`、`req_body_form`、`res_body`、`req_body_other`、`query_path.params`、`checkResponseField`、`checkScript`、`log.data`）用 **JSONB 列**存储
- **主键**：保留自增 bigint（PG `IDENTITY` 列，步长固定 1，不再随机；与 Mongoose 历史无关）
- **索引**：按 `install.js` 行 38-135 的索引清单逐一在 Flyway 中落地（如 `(project_id, path, method)` 复合索引）

**TypeHandler**：实现 `JsonbTypeHandler<T>` 继承 `BaseTypeHandler<T>`，用 Jackson 序列化/反序列化。Mapper XML 中 `jdbcType="OTHER"` + `typeHandler` 引用。

### 2.5 Mock 引擎 Java 实现

替代 `server/middleware/mockServer.js`：

| 原 Node 实现 | Java 实现 |
|---|---|
| `matchApi`（`:param`/`{param}` 动态路由匹配） | `AntPathMatcher` + 自定义 `PathVariableResolver`（参考 `test/server/mockServer.test.js` 的 7 个断言做对照测试） |
| `mockExtra`（`${body.x}` / `${query.x}` 占位） | 自研 `MockExtraRenderer`：用正则 + SpEL 表达式（参考 `test/mock-extra.test.js` 的 6 个子断言） |
| `Mock.mock(res)`（mockjs 模板） | 自研 mockjs Java 端口（`@string`/`@integer`/`@boolean`/`@datetime`/`@cname` 等），覆盖现有用到的指令 |
| `json-schema-faker`（JSON Schema → 样例） | 基于 `networknt/json-schema-validator` 校验 + 自研 `JsonSchemaFaker` 生成器（`type`/`format`/`enum`/`minimum/maximum`/`minItems`/`pattern`） |
| `MockValidator`（`strice` 模式必填校验） | Jakarta Validation + 自定义 `@StrictMode` 校验器 |

**Mock 路由**：单独的 `MockController` + `MockRequestMatcher`，URL `/mock/{projectId}/**`，与正式 API 路由共存。

**项目级 mock 脚本**（`project_mock_script`）：用 GraalVM Polyglot 执行 JS，限制：
- 时间：3 秒超时（`Context.closeAfter(...)`)
- 资源：禁用文件/网络 IO（`HostAccess.NONE`、不暴露 `process`/`require`）
- 注入：`{ ctx, mockJson }` 上下文

> **降级方案**：若 GraalVM Polyglot 在 JDK 25 上有兼容性问题，则本期禁用此功能（前端对应入口置灰），日志记录后端选择。

### 2.6 WebSocket 编辑冲突通知

替代 `server/websocket.js` + `interfaceController.solveConflict`：

- Endpoint：`/ws/interfaces/{id}/conflict`
- 连接时：检查 `edit_uid`，若非 0 且非当前用户则推送冲突；否则置 `edit_uid = 当前用户`
- 断开时：`edit_uid = 0`
- 实现：`HttpSessionHandshakeInterceptor`（拿 JWT）+ `TextWebSocketHandler` + 内存 `ConcurrentHashMap<Long, Set<WebSocketSession>>`

### 2.7 鉴权与权限

- **登录**：`POST /api/v1/auth/login` → 校验密码（BCrypt 替代原 `md5(password+passsalt)`）→ 签发 JWT（jjwt），有效期 7 天
- **当前用户**：JWT 内嵌 `uid` + `roles`，Spring Security `Authentication` 解析
- **Open API**：`/api/v1/open/**` 路径用 `project_token`（AES192 → BCrypt 替代；保留兼容性靠 token 表）
- **权限**：保留 `danger`/`edit`/`view` 三级 + `owner`/`dev`/`guest` 三角色，通过 `@PreAuthorize` 注解或在应用层 Port 中显式检查
- **LDAP**：`spring-security-ldap`，配置开关 `yapi.security.ldap.enabled`（默认 off）

### 2.8 安装向导

替代 `server/install.js`：
- 启动时检查 `yapi.installed` 配置项（Flyway 应用 schema 表）
- 未安装则触发 `Installer`：建管理员账号（密码改为读环境变量 `YAPI_ADMIN_PASSWORD`，避免硬编码）+ 写 `installed=true` 标记
- 提供 CLI：`./mvnw -pl yapi-bootstrap spring-boot:run -Dspring-boot.run.arguments="--install"` 等价于 `npm run install-server`

### 2.9 配置

`application.yml`（可被环境变量覆盖）：

```yaml
yapi:
  port: 3000
  admin-account: admin@admin.com
  installed: false
  jwt:
    secret: ${YAPI_JWT_SECRET:}
    ttl: 7d
  ldap:
    enabled: false
    server: ''
    base-dn: ''
    ...
  mail:
    enabled: false
    host: ''
    port: 465
    username: ''
    password: ''
spring:
  datasource:
    url: jdbc:postgresql://localhost:15433/yapi
    username: yapi
    password: yapi
  flyway:
    enabled: true
    locations: classpath:db/migration
```

---

## 3. 实施计划

### 3.1 阶段划分（三阶段交付）

| 阶段 | 名称 | 交付内容 | 验收点 |
|---|---|---|---|
| **P0** | 骨架与基础设施 | Maven 多模块工程、PG 容器、Flyway 全量 schema、TestContainers 跑通、CI 跑通单测 | `mvn test` 全绿；PG 容器可起停；空 schema 升级到全量 |
| **P1** | 核心域 CRUD + 鉴权 | user/group/project/interface/category/collection/case/log/follow/token 共 10 个域的 CRUD + JWT 鉴权 + 安装向导 | MockMvc 测试覆盖率 ≥ 70% 主路径；Playwright 登录+接口 CRUD 跑通 |
| **P2** | Mock + 邮件 + LDAP | 基础 Mock 引擎（含动态路由 + mockjs + json-schema-faker）+ 邮件 5 场景 + LDAP 可选 | Mock 接口对照测试（用 ava 现有 6 个测试反推用例）全部通过；邮件场景手工触发验收 |
| **P3** | WebSocket + 边缘 | 编辑冲突 ws 通知 + 项目级 mock 脚本（GraalVM） + Open API（自动化测试 trigger 留接口） | 多人编辑场景 e2e 跑通；ws 单测覆盖 |

### 3.2 P0 详细任务（骨架）

1. 创建新工程子目录 `./java/`（与 `./server/`、`./client/` 平级，原 Node 工程不动）
2. 写 parent `pom.xml`：锁定 SB 4.0.x BOM、MyBatis 3.x、jjwt 0.12.x、Flyway 10.x、TestContainers 1.20.x、Jackson 2.17.x
3. 6 个子模块 pom 继承
4. `yapi-bootstrap` 主类 + `application.yml`
5. PG Flyway 初始 schema：根据 §2.4 原则，建 11 张表 + 所有索引
6. **PG 容器脚本** `./java/infra/pg/`：
   - `start-pg.sh`：`podman run -d --name yapi-pg -p 15433:5432 -e POSTGRES_USER=yapi -e POSTGRES_PASSWORD=yapi -e POSTGRES_DB=yapi -v yapi-pg-data:/var/lib/postgresql/data docker.io/library/postgres:latest`
   - `stop-pg.sh`、`reset-pg.sh`
   - 健康检查：`pg_isready -h localhost -p 15433`
   - **明确不动 `local-postgres`**（端口 15432 保留）
7. TestContainers 基类 `BaseIntegrationTest`：用 `PostgreSQLContainer` 拉同一镜像
8. 本地 `mvn verify` 流程跑通

### 3.3 P1 详细任务（核心 CRUD + 鉴权）

按域拆分（每域一个独立提交）：

| 顺序 | 域 | 涉及表 | 主要接口 |
|---|---|---|---|
| 1 | user + auth | user | login、me、reg、list、update、changePassword、avatar |
| 2 | group | group | CRUD + members |
| 3 | project | project | CRUD + members + env + tag + token |
| 4 | interface-cat | interface_cat | CRUD |
| 5 | interface | interface | CRUD + listByCat + listByMenu + save + upIndex |
| 6 | interface-col & case | interface_col、interface_case | CRUD |
| 7 | log + follow | log、follow | list、follow |
| 8 | token & open | token | get、update、open API |
| 9 | installer | （配置项） | `--install` CLI |

每域完成要求：
- Controller（`@RestController` + `@RequestMapping("/api/v1/...")`）
- Application 层 UseCase
- Domain 实体 + Port 接口
- Infrastructure：MyBatis Mapper（XML）+ TypeHandler（JSONB）+ Entity PO
- MockMvc 测试：覆盖成功路径 + 失败路径（鉴权、参数校验、404）
- 单元测试：UseCase + Domain Service
- OpenAPI 注解

### 3.4 P2 详细任务（Mock + 邮件 + LDAP）

1. **Mock 引擎**：
   - `MockController` + `MockRequestMatcher`（注册到 `/mock/**`）
   - `PathMatcher`（移植 `matchApi` 函数 + 7 个断言对照测试）
   - `MockExtraRenderer`（移植 `mockExtra` + 6 个子断言对照）
   - `MockJsTemplateRenderer`（mockjs Java 端口）
   - `JsonSchemaFaker`（基于 networknt）
   - `StrictModeValidator`（替代 `mockValidator`）
2. **邮件**：5 个触发场景全部实现（注册、第三方登录、接口更新、自动化测试失败、通用通知）
3. **LDAP**：`spring-security-ldap` 适配，配置开关默认 off

### 3.5 P3 详细任务（WebSocket + 边缘）

1. **WebSocket**：`/ws/interfaces/{id}/conflict` + `HttpSessionHandshakeInterceptor`
2. **项目级 mock 脚本**（GraalVM Polyglot）：见 §2.5 降级方案
3. **Open API 自动化测试 trigger**（仅触发，不含执行引擎 —— 执行属 `yapi-plugin-test` 不在本期）

### 3.6 现状测试资产盘点 → 需求反推 → 新测试设计

按用户访谈要求，先梳理现有测试 → 反推 → 设计：

**第一步：现状测试资产盘点**（详见 §4.3 + 附录 A）

| 测试文件 | 被测函数 | 反推的需求点 | 在新项目中的对应测试 |
|---|---|---|---|
| `test/server/commons.test.js` | `trim/ltrim/rtrim/handleParams/verifyPath/sandbox/handleVarPath` | 字符串工具、参数清洗、路径校验、沙箱执行 | `StringUtilsTest`、`ApiPathValidatorTest`、`PathVariableResolverTest`、（sandbox P3 单独覆盖） |
| `test/server/mockServer.test.js` | `matchApi` | 动态路由匹配（`:param`、`{param}`） | `PathMatcherTest`（保留 7 个断言做对照） |
| `test/common/common.test.js` | `handleParamsValue`、`schemaValidator` | 模板字符串替换（`{{ x \| upper }}`）、JSON Schema 校验 | `TemplateRendererTest`、`JsonSchemaValidatorTest` |
| `test/common/mergeJsonSchema.test.js` | `mergeJsonSchema` | JSON Schema 合并（基础类型/object/array） | `JsonSchemaMergerTest` |
| `test/lib.test.js` | `initPlugins`、`jsonEqual`、`isDeepMatch` | 插件初始化、JSON 深度比较 | `JsonMatchTest`（插件本期不实现，`initPlugins` 对应测试跳过） |
| `test/mock-extra.test.js` | `mockExtra` | `${body.x}`/`${query.x}` 占位符 | `MockExtraRendererTest`（保留 6 个子断言做对照） |

**第二步：需求反推** —— 每个被测函数对应到 §3.3-3.5 的某个 UseCase/Port，明确「为什么需要这个能力」。

**第三步：新测试设计** —— 见 §4 测试方法。

---

## 4. 测试方法

### 4.1 测试金字塔（按用户访谈结论）

```
                  ▲
                  │ Playwright e2e（少量，端到端关键流程）
                  │
              ┌───┴───┐
              │ MockMvc + @SpringBootTest + TestContainers PG（中量，每个 Controller） │
              └───┬───┘
                  │
              ┌───┴────────┐
              │ JUnit 5 单测（大量，纯逻辑：utils/domain service/mock engine） │
              └────────────┘
```

### 4.2 各层技术选型与覆盖目标

| 层 | 框架 | 覆盖目标 | 运行依赖 |
|---|---|---|---|
| 单元测试 | JUnit 5 + Mockito | `infrastructure/mock/`、`commons` 工具类、Domain Service；行覆盖 ≥ 70% | 无（纯 JVM） |
| Web 层切片 | `@WebMvcTest` + MockMvc + `@WithMockUser` | Controller 路由、参数校验、错误码 | 无（用 `@MockBean` 替换 Port） |
| 集成测试 | `@SpringBootTest` + TestContainers PG（`PostgreSQLContainer`，复用 `postgres:latest` 镜像） | Mapper、TypeHandler、Flyway migration、Repository 实现 | Docker/Podman |
| 端到端 | Playwright Java + `@SpringBootTest(webEnvironment=RANDOM_PORT)` + 真实 PG 容器 | 登录→建项目→建接口→触发 mock→看日志 关键路径 | PG 容器 + Java 后端 + React 静态资源（`client/dist`，由 Spring Boot 静态资源服务） |

### 4.3 测试基线对照（保留 ava 测试的「等价用例」）

按 §3.6 的反推，把现有 ava 测试中**与插件无关的部分**逐一翻译为 JUnit 5 测试，作为「需求回归基线」：

| ava 测试 | 新 JUnit 5 测试 | 备注 |
|---|---|---|
| `commons.test.js::trim/ltrim/rtrim` | `StringUtilsTest` | `commons/utils/StringUtils.java` |
| `commons.test.js::handleParams` | `ParamSanitizerTest` | 输入清洗逻辑 |
| `commons.test.js::verifyPath` | `ApiPathValidatorTest` | API path 校验规则 |
| `commons.test.js::sandbox` | （P3 用 GraalVM 沙箱时单独覆盖） | |
| `commons.test.js::handleVarPath` | `PathVariableResolverTest` | |
| `mockServer.test.js::matchApi` | `PathMatcherTest` | **重点**：保留 7 个断言做对照 |
| `common/common.test.js::handleParamsValue` | `TemplateRendererTest` | `{{ x \| upper }}` 等 |
| `common/common.test.js::schemaValidator` | `JsonSchemaValidatorTest` | networknt |
| `common/mergeJsonSchema.test.js::mergeJsonSchema` | `JsonSchemaMergerTest` | |
| `lib.test.js::jsonEqual`、`isDeepMatch` | `JsonMatchTest` | |
| `lib.test.js::initPlugins` | （跳过：插件本期不实现） | |
| `mock-extra.test.js::mockExtra` | `MockExtraRendererTest` | **重点**：保留 6 个子断言做对照 |

### 4.4 测试运行

- **本地一键**：`mvn verify`（跑全部单测 + 集成测试 + Playwright e2e）
- **快迭代**：`mvn test -pl yapi-infrastructure` 只跑单测
- **Playwright**：`mvn test -Dtest="*E2ETest"`（标 `@Tag("e2e")`）

---

## 5. 验收标准

### 5.1 P0 验收

- [ ] `mvn -version`、`java -version` 显示 JDK 25
- [ ] `mvn clean install` 全模块构建成功
- [ ] `bash ./java/infra/pg/start-pg.sh` 起容器，`pg_isready -h localhost -p 15433` 返回 OK
- [ ] **`podman ps` 确认 `local-postgres` 仍在 15432 未被动过**
- [ ] `mvn test` 通过（至少骨架的 smoke test）
- [ ] Flyway 全量 schema 应用成功，11 张表 + 全部索引存在

### 5.2 P1 验收

- [ ] 10 个域全部 CRUD 可用，Swagger UI (`/swagger-ui.html`) 可见全部接口
- [ ] `--install` CLI 可创建 admin 账号，admin 可登录
- [ ] JWT 鉴权生效，未登录访问受保护接口返回 401
- [ ] MockMvc 测试通过率 100%，主路径（CRUD + 鉴权）覆盖 ≥ 70%
- [ ] Playwright e2e：登录 → 建分组 → 建项目 → 建分类 → 建接口 → 查列表 → 改接口 → 删接口 全流程跑通
- [ ] **测试基线对照**：§4.3 中 11 个新 JUnit 测试（不含跳过的 1 个）全部通过

### 5.3 P2 验收

- [ ] `/mock/{projectId}/**` 路由可命中接口定义并返回 mock 数据
- [ ] **PathMatcherTest**（保留 `matchApi` 的 7 个断言）全部通过
- [ ] **MockExtraRendererTest**（保留 `mockExtra` 的 6 个子断言）全部通过
- [ ] Mockjs 模板渲染（`@string`/`@integer`/`@cname`/`@datetime`）正确
- [ ] JSON Schema Faker 生成的样例通过 schema 校验
- [ ] 5 个邮件触发场景手工触发可收到邮件（用 MailHog 或 mailtrap 验证）
- [ ] LDAP 在 `enabled=false` 时无副作用；`enabled=true` 时可绑定测试 LDAP 服务器

### 5.4 P3 验收

- [ ] WebSocket `/ws/interfaces/{id}/conflict` 连接握手成功
- [ ] 用户 A 编辑某接口时，用户 B 同时连接收到冲突消息
- [ ] 用户 A 断开后，B 可正常编辑
- [ ] （可选）项目级 mock 脚本（GraalVM）可执行 `${body.x}` 等简单 JS，3 秒超时生效
- [ ] 全部 e2e 测试通过率 100%

### 5.5 整体验收

**工程质量类**：
- [ ] `mvn verify` 在干净的 PG 容器上一次跑通
- [ ] 测试覆盖率报告（JaCoCo）：行覆盖 ≥ 60%，分支覆盖 ≥ 50%
- [ ] OpenAPI 3 文档可导出，且与实际实现一致
- [ ] 文档：`plan/PLAN.md`、`plan/test-survey.md`、`./java/README.md`、`./java/infra/pg/README.md`

**前端页面级业务流程验收**（按 `client/containers/` 实际页面分组，每页用 Playwright 走完一条完整业务主线，作为整体上线门槛）：

> 页面源参考自 `client/containers/` 下的真实路由组件。每条都用 Playwright Java 编写为 `@Tag("e2e-page")` 的端到端用例，配合 PG 容器 + Java 后端 + React 静态资源（`client/dist` 由 Spring Boot 静态资源服务）。

- [ ] **登录注册页**（`Login/Login.js` + `Login/Reg.js`）
  - 普通账号注册 → 收到注册邮件 → 用新账号登录成功
  - 错误密码登录失败，返回 401 + `AUTH_FAILED`
  - JWT 过期后刷新登录态
- [ ] **首页/工作台**（`Home/Home.js`）
  - 顶部展示「我的项目」「我的关注」「最新动态」三个区块
  - 三块数据分别走 `/api/v1/users/me/projects`、`/users/me/follows`、`/logs?type=user&typeId=me`
- [ ] **新建项目页**（`AddProject/AddProject.js`）
  - 选分组 → 填基本信息（名称/basepath/描述）→ 提交 → 跳转到新项目 Interface 页
  - basepath 重复时返回 `VALIDATION_FAILED`
- [ ] **分组页**（`Group/Group.js` 及子页 `GroupList`/`ProjectList`/`GroupSetting`/`GroupLog`/`MemberList`）
  - 新建分组 → 列表出现 → 设置改名 → 删除（owner 权限校验：dev 角色删除返回 403）
  - 成员管理：邀请成员 → 改角色（owner/dev/guest）→ 移除成员
  - 分组动态页按时间倒序展示操作日志
- [ ] **接口列表页**（`Project/Interface/InterfaceList`）
  - 按分类树展示接口 → 切换分类过滤 → 搜索接口名/路径命中
  - 新建分类 → 拖拽排序接口（`upIndex`/`upCatIndex` 接口校验）
  - 接口详情页：编辑 query/header/body（form/json-schema 切换）→ 保存 → 历史动态出现
- [ ] **接口 Run 调试页**（`Project/Interface/InterfaceList/Run`）
  - 选环境（用 `ProjectEnv` 配的 env）→ 填参数 → 发起请求 → 看响应/耗时/headers
  - 涉及全局脚本 `pre_script` / `after_script` 时执行不报错
- [ ] **接口用例集合页**（`Project/Interface/InterfaceCol`）
  - 新建集合 → 添加 case → 拖拽排序 → 复制 case 到另一集合（`cloneCaseList`）
  - 集合级断言（`checkResponseField` / `checkScript`）配置保存读取正确
- [ ] **项目动态页**（`Project/Activity/Activity.js`）
  - 按时间倒序展示当前项目所有接口/成员变更日志
  - 翻页加载更多
- [ ] **项目设置页群**（`Project/Setting/` 下六个子页）
  - **ProjectMessage**：基本信息改名 + 标签增删（`upTag`）
  - **ProjectMember**：成员管理（同分组 MemberList 流程）
  - **ProjectEnv**：增删环境配置（含 header 数组、global 变量数组），切换默认环境
  - **ProjectData**：token 管理（生成/重置），用 token 调用 `/api/v1/open/**` 鉴权通过
  - **ProjectMock**：项目级 mock 开关 + `project_mock_script`（P3 启用）保存生效
  - **ProjectRequest**：`pre_script` / `after_script` / `project_mock_script` 保存生效
- [ ] **用户中心**（`User/User.js` + `Profile` + `List`）
  - Profile：改用户名/邮箱/密码（旧密码校验）→ 上传头像 → 头像持久化（avatar 表 + base64）
  - List：管理员可见全量用户列表（仅 `admin` 角色；非 admin 返回 403）
- [ ] **动态消息页**（`News/News.js` + `NewsTimeline` + `NewsList`）
  - 全站动态时间线，按 user/group/project 过滤
  - 单条动态详情可点击跳转
- [ ] **我的关注页**（`Follows/Follows.js`）
  - 列出关注的项目 → 取消关注 → 列表实时更新
  - 关注/取消关注的接口变更邮件通知（结合 `email_notice` 开关）

> 每个页面的 Playwright 用例都需要：登录态构造（注册一个测试账号或用 `--install` 创建的 admin）→ 准备数据 → 执行业务动作 → 断言 UI + 断言 DB 状态（通过集成测试 Mapper 查 PG 验证）。

**跨页面一致性验收**：
- [ ] 接口编辑后，分组页/项目页/动态页/News 页都能看到对应变更
- [ ] 删除分组时，下属项目和接口联动删除（或软删，依设计），日志记录可追溯
- [ ] 多端登录态一致：A 端登录 → B 端访问受保护资源 200；A 端改密 → B 端 JWT 失效

---

## 6. 关键风险与缓解

| 风险 | 缓解 |
|---|---|
| Spring Boot 4 + 部分 starter 生态未跟上（如 springdoc） | P0 阶段先用 `spring-boot-starter-web`/`-security`/`-validation`/`-jdbc`/`-mail`/`-websocket` 这几个核心 starter，验证版本兼容；springdoc 不上则用 Spring 自带的 `/actuator/mappings` + 手写 OpenAPI YAML |
| MyBatis JSONB TypeHandler 写起来繁琐 | 用 `JacksonTypeHandler`（MyBatis-Spring 已有）+ `@MappedTypes`；只在自定义复杂类型时写 `JsonbTypeHandler<T>` |
| mockjs Java 端口工作量被低估 | 现有项目用到的 mockjs 指令有限（看 `mock-extra.js` + `mockServer.js`），先支持 `@string/@integer/@boolean/@datetime/@cname/@ctitle/@cparagraph/@natural/@pick/@url`，其他后置 |
| GraalVM Polyglot 在 JDK 25 上有兼容性 | 降级方案：禁用项目级 mock 脚本，仅保留内置 mock |
| Playwright e2e 需要前端可运行 | 前端用 `npm run build-client` 产出 `client/dist`，拷贝到 `./java/yapi-bootstrap/src/main/resources/static/` 或用 `spring.web.resources.static-locations` 指向 |
| 工程目录与原 Node 工程冲突 | `./java/` 子目录隔离；`.gitignore` 在子目录内独立配置；原 `server/` `client/` `package.json` 完全不动 |

---

## 7. 关键文件清单（待创建）

> 以下文件在 P0-P3 各阶段创建，不在本计划阶段落地。

```
./java/                                             # 新工程根（原 Node 工程不动）
├── pom.xml                                          # parent
├── yapi-api/pom.xml
├── yapi-domain/pom.xml
├── yapi-application/pom.xml
├── yapi-infrastructure/pom.xml
├── yapi-web/pom.xml
├── yapi-bootstrap/
│   ├── pom.xml
│   └── src/main/
│       ├── java/dev/yapi/bootstrap/YapiApplication.java
│       └── resources/
│           ├── application.yml
│           └── db/migration/
│               └── V1__init_schema.sql              # 11 张表 + 索引
├── infra/pg/
│   ├── start-pg.sh
│   ├── stop-pg.sh
│   ├── reset-pg.sh
│   └── README.md
└── README.md

./plan/
├── PLAN.md                                          # 本文档
└── test-survey.md                                   # 附录 A 详细版（P0 阶段补齐）
```

## 8. 复用的现有资产（不重写）

- **React 前端** `./client/` 原样保留，仅 `./client/reducer/middleware/messageMiddleware.js` 改造为新错误格式（或加 axios 响应拦截器兼容）
- **静态资源** `./static/`（iconfont 等）
- **PG 镜像** `docker.io/library/postgres:latest`（已 pull 本地）

---

## 附录 A：现状测试资产盘点（占位，P0 阶段落地到 `plan/test-survey.md`）

详见 §3.6 与 §4.3 表格。完整版包含每个 ava 测试的断言清单、对应的 Java 测试用例代码骨架、覆盖率目标。

## 附录 B：Podman 操作清单

```bash
# 检查现有服务（不动）
podman ps                                            # 应看到 local-postgres 15432

# 起新的专用 PG（独立端口/卷/容器）
podman run -d --name yapi-pg \
  -p 15433:5432 \
  -e POSTGRES_USER=yapi \
  -e POSTGRES_PASSWORD=yapi \
  -e POSTGRES_DB=yapi \
  -v yapi-pg-data:/var/lib/postgresql/data \
  docker.io/library/postgres:latest

# 健康检查
podman exec yapi-pg pg_isready -U yapi

# 停止/重启/删除
podman stop yapi-pg
podman start yapi-pg
podman rm -f yapi-pg       # 数据卷 yapi-pg-data 保留
podman volume rm yapi-pg-data  # 彻底清数据
```

> **TestContainers** 用同一镜像，每次测试起新容器（随机端口），不与 `yapi-pg` 冲突。
