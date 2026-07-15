# yapi-pro PostgreSQL 容器

yapi-pro Java 后端使用的独立 PostgreSQL 容器，**与 `local-postgres`（端口 15432）完全隔离**。

## 设计原则

- **不动 `local-postgres`**：本容器使用独立端口 `15433`、独立卷 `yapi-pg-data`、独立容器名 `yapi-pg`
- **复用本地镜像**：直接使用已 pull 的 `docker.io/library/postgres:latest`
- **TestContainers 用同一镜像**：测试期间随机端口起临时容器，与本容器互不干扰

## 容器参数

| 项 | 值 |
|---|---|
| 容器名 | `yapi-pg` |
| 镜像 | `docker.io/library/postgres:latest` |
| 宿主端口 | `15433` |
| 容器端口 | `5432` |
| 用户/密码/库 | `yapi` / `yapi` / `yapi` |
| 数据卷 | `yapi-pg-data` |
| JDBC URL | `jdbc:postgresql://localhost:15433/yapi` |

环境变量覆盖（可选）：

- `YAPI_PG_IMAGE`、`YAPI_PG_CONTAINER`、`YAPI_PG_HOST_PORT`、`YAPI_PG_USER`、`YAPI_PG_PASSWORD`、`YAPI_PG_DB`、`YAPI_PG_VOLUME`

## 常用命令

```bash
# 启动（若已存在则复用）
bash start-pg.sh

# 健康检查
pg_isready -h localhost -p 15433
# 或
podman exec yapi-pg pg_isready -U yapi

# 连接
psql -h localhost -p 15433 -U yapi -d yapi

# 停止（数据保留）
bash stop-pg.sh

# 彻底重置（删容器+卷，不可逆）
bash reset-pg.sh
# 或非交互（CI 用）：
YAPI_RESET_CONFIRM=yes bash reset-pg.sh
```

## 验证 `local-postgres` 未被动过

```bash
$ podman ps --format '{{.Names}} {{.Ports}}' | grep postgres
local-postgres  0.0.0.0:15432->5432/tcp
yapi-pg         0.0.0.0:15433->5432/tcp
```

两个容器应同时存在，端口互不冲突。

## 与 Spring Boot 配合

`application.yml` 默认指向 `localhost:15433/yapi`，可直接：

```bash
bash start-pg.sh
./mvnw -pl yapi-bootstrap spring-boot:run
```

## 与 TestContainers 配合

集成测试不依赖此容器。`BaseIntegrationTest` 用 `PostgreSQLContainer` 拉同一镜像，每次测试随机端口起一个新实例。详见 `yapi-infrastructure/src/test/java/.../BaseIntegrationTest.java`。
