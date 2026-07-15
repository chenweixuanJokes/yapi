#!/usr/bin/env bash
# 停止 yapi-pro PostgreSQL 容器（数据卷保留）
set -euo pipefail

CONTAINER_NAME="${YAPI_PG_CONTAINER:-yapi-pg}"

if command -v podman >/dev/null 2>&1; then
  RT=podman
elif command -v docker >/dev/null 2>&1; then
  RT=docker
else
  echo "ERROR: 未找到 podman 或 docker。" >&2
  exit 1
fi

if $RT ps --format '{{.Names}}' | grep -qx "$CONTAINER_NAME"; then
  echo "==> 停止容器 $CONTAINER_NAME"
  $RT stop "$CONTAINER_NAME"
  echo "==> 已停止（数据卷保留，重启用 start-pg.sh，彻底清数据用 reset-pg.sh）"
else
  echo "==> 容器 $CONTAINER_NAME 未在运行。"
fi
