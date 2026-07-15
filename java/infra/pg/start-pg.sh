#!/usr/bin/env bash
# 启动 yapi-pro 专用的 PostgreSQL 容器（独立端口/卷/容器，不动 local-postgres）
# - 端口：宿主 15433 -> 容器 5432
# - 卷：yapi-pg-data（持久化）
# - 镜像：docker.io/library/postgres:latest（与 TestContainers 同镜像）
set -euo pipefail

IMAGE="${YAPI_PG_IMAGE:-docker.io/library/postgres:latest}"
CONTAINER_NAME="${YAPI_PG_CONTAINER:-yapi-pg}"
HOST_PORT="${YAPI_PG_HOST_PORT:-15433}"
CONTAINER_USER="${YAPI_PG_USER:-yapi}"
CONTAINER_PASSWORD="${YAPI_PG_PASSWORD:-yapi}"
CONTAINER_DB="${YAPI_PG_DB:-yapi}"
VOLUME_NAME="${YAPI_PG_VOLUME:-yapi-pg-data}"

# 选择可用的容器运行时（优先 podman，回退 docker）
if command -v podman >/dev/null 2>&1; then
  RT=podman
elif command -v docker >/dev/null 2>&1; then
  RT=docker
else
  echo "ERROR: 未找到 podman 或 docker，请先安装其中之一。" >&2
  exit 1
fi

echo "==> 使用容器运行时: $RT"
echo "==> 镜像: $IMAGE"
echo "==> 容器名: $CONTAINER_NAME"
echo "==> 端口映射: 0.0.0.0:${HOST_PORT} -> 5432"

# 已运行则跳过
if $RT ps --format '{{.Names}}' | grep -qx "$CONTAINER_NAME"; then
  echo "==> 容器 $CONTAINER_NAME 已在运行，跳过启动。"
else
  # 存在但未运行则启动
  if $RT ps -a --format '{{.Names}}' | grep -qx "$CONTAINER_NAME"; then
    echo "==> 容器 $CONTAINER_NAME 存在但未运行，启动之..."
    $RT start "$CONTAINER_NAME"
  else
    echo "==> 创建并启动新容器..."
    $RT run -d \
      --name "$CONTAINER_NAME" \
      -p "${HOST_PORT}:5432" \
      -e "POSTGRES_USER=${CONTAINER_USER}" \
      -e "POSTGRES_PASSWORD=${CONTAINER_PASSWORD}" \
      -e "POSTGRES_DB=${CONTAINER_DB}" \
      -v "${VOLUME_NAME}:/var/lib/postgresql" \
      "$IMAGE"
  fi
fi

# 健康检查（最多等 30 秒）
echo "==> 等待 PostgreSQL 就绪..."
for i in $(seq 1 30); do
  if $RT exec "$CONTAINER_NAME" pg_isready -U "$CONTAINER_USER" >/dev/null 2>&1; then
    echo "==> PostgreSQL 已就绪 (尝试 $i 次)"
    echo "==> 连接串: jdbc:postgresql://localhost:${HOST_PORT}/${CONTAINER_DB}"
    exit 0
  fi
  sleep 1
done

echo "ERROR: PostgreSQL 30 秒内未就绪，请检查容器日志：$RT logs $CONTAINER_NAME" >&2
exit 1
