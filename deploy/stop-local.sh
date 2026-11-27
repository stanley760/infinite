#!/usr/bin/env bash
# 停止本地业务应用；加 --down 时同时停止并移除 Docker 中间件容器
set -uo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_DIR="$ROOT/deploy"
LOG_DIR="$ENV_DIR/logs"

for pidfile in "$LOG_DIR"/*.pid; do
  [ -e "$pidfile" ] || continue
  name="$(basename "$pidfile" .pid)"
  pid="$(cat "$pidfile")"
  if kill -0 "$pid" 2>/dev/null; then
    kill "$pid" && echo "[stop] $name (pid $pid)"
  fi
  rm -f "$pidfile"
done

if [ "${1:-}" = "--down" ]; then
  COMPOSE_ARGS=()
  # 监控容器在 Compose profile 中，需显式带上 profile 才能一并停止
  if [ "${START_MONITORING:-true}" = "true" ]; then
    COMPOSE_ARGS+=(--profile monitoring)
  fi
  docker compose "${COMPOSE_ARGS[@]}" -f "$ENV_DIR/docker-compose.yml" down --remove-orphans
fi
