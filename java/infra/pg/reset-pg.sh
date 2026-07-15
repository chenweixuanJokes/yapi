#!/usr/bin/env bash
# 彻底重置 yapi-pro PostgreSQL：删除容器 + 数据卷（不可逆）
# 默认行为会要求确认；YAPI_RESET_CONFIRM=yes 跳过确认（用于 CI）
set -euo pipefail

CONTAINER_NAME="${YAPI_PG_CONTAINER:-yapi-pg}"
VOLUME_NAME="${YAPI_PG_VOLUME:-yapi-pg-data}"

if command -v podman >/dev/null 2>&1; then
  RT=podman
elif command -v docker >/dev/null 2>&1; then
  RT=docker
else
  echo "ERROR: 未找到 podman 或 docker。" >&2
  exit 1
fi

if [[ "${YAPI_RESET_CONFIRM:-no}" != "yes" ]]; then
  read -rp "将删除容器 $CONTAINER_NAME 与卷 $VOLUME_NAME，所有数据丢失。确认？[y/N] " ans
  if [[ "$ans" != "y" && "$ans" != "Y" ]]; then
    echo "==> 已取消。"
    exit 0
  fi
fi

echo "==> 删除容器 $CONTAINER_NAME（若存在）"
$RT rm -f "$CONTAINER_NAME" 2>/dev/null || true

echo "==> 删除卷 $VOLUME_NAME"
if $RT volume exists "$VOLUME_NAME" 2>/dev/null; then
  $RT volume rm "$VOLUME_NAME"
elif $RT volume ls --format '{{.Name}}' | grep -qx "$VOLUME_NAME"; then
  $RT volume rm "$VOLUME_NAME"
else
  echo "==> 卷不存在，跳过。"
fi

echo "==> 重置完成。下次执行 start-pg.sh 将创建空库。"
