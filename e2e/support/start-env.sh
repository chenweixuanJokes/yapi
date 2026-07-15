#!/usr/bin/env bash
# E2E 环境启动脚本（由 Playwright webServer 调用）：
#   1) build 前端 → client/dist（确保测到工作区最新适配代码）
#   2) 起 PostgreSQL 容器（幂等）
#   3) 前台 exec 起 Java jar（Playwright 据此监控端口 3000，测完自动回收）
set -euo pipefail

# 切到项目根目录（本脚本位于 e2e/support/）
cd "$(dirname "$0")/../.."

# JDK 25
export JAVA_HOME="${JAVA_HOME:-/Users/chenwx57/Library/Java/JavaVirtualMachines/temurin-25.0.3/Contents/Home}"

# 1) build 前端（E2E_NO_BUILD=1 时跳过，用于加速重复运行）
if [ "${E2E_NO_BUILD:-0}" != "1" ]; then
  echo "[e2e] building client (vite)..."
  npm run build-client
fi

# 2) 起 PG（脚本内部幂等：容器已存在则直接返回）
echo "[e2e] ensuring postgres (yapi-pg:15433)..."
bash java/infra/pg/start-pg.sh || true

# 3) 起 Java 后端（前台，供 webServer 监控；admin 账号由 install 在首次启动创建）
echo "[e2e] starting java backend on :3000..."
exec "${JAVA_HOME}/bin/java" \
  -jar java/yapi-bootstrap/target/yapi-bootstrap-1.0.0-SNAPSHOT.jar
