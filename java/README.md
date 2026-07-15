# yapi-pro Java 后端

YApi Pro 后端的 Java 重写版（位于 `./java/`，与原 Node 工程 `./server/` `./client/` 平级共存，互不污染）。

- **JDK**：25 LTS
- **框架**：Spring Boot 4.0.x
- **数据库**：PostgreSQL 18（独立容器，端口 15433）
- **ORM**：MyBatis-Spring 3.x（原生 mapper XML，**不**用 MyBatis-Plus）
- **迁移**：Flyway
- **构建**：Maven 多模块（DDD 分层）

## 模块结构

```
java/
├── pom.xml                    # parent
├── yapi-api/                  # 对外契约：DTO、错误码、OpenAPI 注解
├── yapi-domain/               # 领域层：实体、端口接口、领域异常
├── yapi-application/          # 应用层：UseCase、事务边界
├── yapi-infrastructure/       # 基础设施：MyBatis、Security、Mail、Mock、WS
├── yapi-web/                  # Web 层：Controller、异常处理
├── yapi-bootstrap/            # 启动模块：main、application.yml、Flyway
└── infra/pg/                  # PG 容器脚本
```

依赖方向：`web → application → domain ← infrastructure`，`bootstrap` 聚合所有。

## 准备环境

```bash
# 1) 起 PG 容器（端口 15433，不动 local-postgres）
bash infra/pg/start-pg.sh

# 2) 构建全部模块
./mvnw -pl yapi-bootstrap -am clean install
```

## 一键测试

```bash
# 全量（含集成测试，需要 Docker/Podman）
./mvnw verify

# 仅单测（快迭代）
./mvnw test -pl yapi-infrastructure

# 仅 e2e（带 @Tag("e2e")）
./mvnw test -Dtest="*E2ETest" -Dgroups=e2e
```

## 安装向导（首装 admin）

```bash
# 创建管理员账号（密码读环境变量 YAPI_ADMIN_PASSWORD）
YAPI_ADMIN_PASSWORD=your-secret \
./mvnw -pl yapi-bootstrap spring-boot:run -Dspring-boot.run.arguments="--install"
```

## 关键配置

环境变量（见 `application.yml`）：

| 变量 | 默认 | 说明 |
|---|---|---|
| `YAPI_PG_HOST` | `localhost` | PG 主机 |
| `YAPI_PG_PORT` | `15433` | PG 端口（独立，不动 local-postgres） |
| `YAPI_PG_DB` | `yapi` | PG 库名 |
| `YAPI_JWT_SECRET` | dev 占位 | JWT 签名密钥，**生产必须改** |
| `YAPI_ADMIN_ACCOUNT` | `admin@admin.com` | 安装向导创建的 admin 邮箱 |
| `YAPI_ADMIN_PASSWORD` | `ymfe.org` | 安装向导创建的 admin 密码 |
| `YAPI_LDAP_ENABLED` | `false` | 是否启用 LDAP |
| `YAPI_MAIL_ENABLED` | `false` | 是否启用邮件 |

## API 文档

启动后访问：

- Swagger UI：`http://localhost:3000/swagger-ui.html`
- OpenAPI JSON：`http://localhost:3000/v3/api-docs`

## 与原 Node 工程的关系

- 原 Node 后端 `./server/`、前端 `./client/`、`package.json` 等完全不动
- Java 后端是新工程，不与原工程共享数据（空库起步，无数据迁移）
- 前端适配：axios 响应拦截器把 snake_case → camelCase（单独 PR）

## 测试金字塔

| 层 | 框架 | 覆盖 |
|---|---|---|
| 单元 | JUnit 5 + Mockito | utils、mock 引擎、domain service |
| Web 切片 | `@WebMvcTest` + MockMvc | Controller 路由 + 参数校验 |
| 集成 | `@SpringBootTest` + TestContainers PG | Mapper、TypeHandler、Flyway |
| e2e | Playwright Java | 关键业务流程 |

## PG 容器

详见 [`infra/pg/README.md`](infra/pg/README.md)。

## 计划与盘点文档

- [`../plan/PLAN.md`](../plan/PLAN.md) — 总体计划（P0-P3）
- [`../plan/test-survey.md`](../plan/test-survey.md) — 测试资产盘点 → 需求反推 → 新测试设计
