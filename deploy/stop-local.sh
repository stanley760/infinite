#!/usr/bin/env bash
# 停止本地业务应用（gateway / system / infrabase / admin-web）
# 用法：bash deploy/stop-local.sh              只停应用，中间件容器保留
#       bash deploy/stop-local.sh --down      同时 docker compose down 停止并移除中间件容器
#       START_MONITORING=false bash deploy/stop-local.sh --down   不带 monitoring profile
#       bash deploy/stop-local.sh --only gateway,system           只停指定应用（start-local.sh 的 Ctrl+C 钩子用）
# Windows 可直接双击 stop-local.bat（等价 bash stop-local.sh，可传 --down）
set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_DIR="$ROOT/deploy"
LOG_DIR="$ENV_DIR/logs"
COMPOSE_FILE="$ENV_DIR/docker-compose.yml"

# 停止范围：pid 文件之外还要按端口兜底（端口映射见下方 app_port，与 start-local.sh 是同一份约定）
APP_NAMES="gateway system infrabase admin-web"

app_port() {
  case "$1" in
    gateway)   echo 9000 ;;
    system)    echo 9001 ;;
    infrabase) echo 9999 ;;
    admin-web) echo 5173 ;;
    *)         echo "" ;;
  esac
}

DO_DOWN=false
ONLY=""
while [ $# -gt 0 ]; do
  case "$1" in
    --down) DO_DOWN=true ;;
    --only)
      # 缺参数时直接失败：宁可停不下来，也不要因为漏写应用名把范围放大到全部应用
      if [ $# -ge 2 ]; then
        ONLY="$2"; shift
      else
        echo "[error] --only 后面需要应用名（逗号分隔），例如 --only gateway,system" >&2
        exit 1
      fi
      ;;
    --only=*) ONLY="${1#--only=}" ;;
    *) echo "[warn] 忽略未知参数 $1" >&2 ;;
  esac
  shift
done

# 未指定 --only 时停止全部应用；指定时只碰列表里的（Ctrl+C 钩子用，避免误杀别处的实例）
selected() {
  [ -z "$ONLY" ] && return 0
  case ",$ONLY," in
    *",$1,"*) return 0 ;;
    *) return 1 ;;
  esac
}

IS_WINDOWS=false
case "$(uname -s 2>/dev/null)" in
  MINGW*|MSYS*|CYGWIN*) IS_WINDOWS=true ;;
esac

# 按端口找占用进程：Git Bash 里上一个会话记录的 MSYS2 pid 未必还能 kill 得到，
# 而 Windows 真实 pid 是唯一可靠的抓手（也是清掉 pnpm→cross-env→node 进程树的前提）。
port_pids() {
  local port="$1"
  if [ "$IS_WINDOWS" = "true" ]; then
    netstat -ano 2>/dev/null | tr -d '\r' \
      | awk -v p=":$port" '$1 == "TCP" && $2 ~ p"$" && $4 == "LISTENING" { print $5 }' | sort -u
  elif command -v ss >/dev/null 2>&1; then
    ss -ltnp 2>/dev/null | grep -E "[:.]${port}[[:space:]]" \
      | sed -n 's|.*pid=\([0-9][0-9]*\).*|\1|p' | sort -u
  elif command -v lsof >/dev/null 2>&1; then
    lsof -nP -tiTCP:"$port" -sTCP:LISTEN 2>/dev/null | sort -u
  fi
}

kill_port_owners() {
  local port="$1" pid left=""
  for pid in $(port_pids "$port"); do
    [ -n "$pid" ] || continue
    if [ "$IS_WINDOWS" = "true" ]; then
      # //PID 是 MSYS 的转义写法；//T //F 连进程树一起杀，vite 的孙进程才不会残留
      if taskkill //PID "$pid" //T //F >/dev/null 2>&1; then
        echo "[stop] 端口 $port 残留进程树已清理 (winpid $pid)"
      fi
    else
      kill -TERM -- "$pid" 2>/dev/null && echo "[stop] 端口 $port 残留进程已停止 (pid $pid)"
    fi
  done
  for pid in $(port_pids "$port"); do
    [ -n "$pid" ] && left+="$pid "
  done
  [ -z "$left" ] || echo "[warn] 端口 $port 仍被占用（pid ${left% }），请手工确认" >&2
}

echo "[stop] stopping local apps ..."
KILLED_PORTS=""

# ---------- 1. 先按 pid 文件停（setsid 启动的记录带 pg: 前缀，可整组 kill） ----------
for pidfile in "$LOG_DIR"/*.pid; do
  [ -e "$pidfile" ] || continue
  name="$(basename "$pidfile" .pid)"
  selected "$name" || continue
  raw="$(tr -d '\r\n' < "$pidfile")"
  pid="${raw#pg:}"
  case "$pid" in
    ''|*[!0-9]*)
      echo "[stop] $name：pid 文件内容无效（${raw:-空}），改由端口兜底清理"
      rm -f "$pidfile"
      continue
      ;;
  esac
  if kill -0 "$pid" 2>/dev/null; then
    app_port_now="$(app_port "$name")"
    if [ "${raw#pg:}" != "$raw" ] && kill -TERM -- "-$pid" 2>/dev/null; then
      echo "[stop] $name (pgid $pid) stopped"; KILLED_PORTS+="$app_port_now "
    elif kill "$pid" 2>/dev/null; then
      echo "[stop] $name (pid $pid) stopped"; KILLED_PORTS+="$app_port_now "
    else
      echo "[warn] $name (pid $pid) 结束失败，交给端口兜底" >&2
    fi
  fi
  rm -f "$pidfile"
done

# 刚收到 TERM 的 JVM 还要几秒才释放端口，先等它自己退，避免把正常退出误判成残留再强杀一次。
# 只复查本次真杀过的端口，没动过的端口直接进下一轮兜底。
for _round in 1 2 3 4 5 6 7 8; do
  pending=""
  for port in $KILLED_PORTS; do
    [ -n "$(port_pids "$port")" ] && pending+="$port "
  done
  [ -n "${pending// /}" ] || break
  KILLED_PORTS="$pending"
  sleep 1
done

# ---------- 2. 再按端口兜底（孤儿进程、pid 文件丢失、pnpm 派生的 node 孙进程） ----------
for name in $APP_NAMES; do
  selected "$name" || continue
  port="$(app_port "$name")"
  [ -n "$port" ] || continue
  kill_port_owners "$port"
done

# ---------- 3. --down：停止并移除中间件容器 ----------
if [ "$DO_DOWN" = "true" ]; then
  if ! command -v docker >/dev/null 2>&1; then
    echo "[error] 未找到 docker，无法执行 compose down" >&2
    exit 1
  fi
  COMPOSE_ARGS=()
  # 监控容器在 Compose profile 中，需显式带上 profile 才能一并停止
  if [ "${START_MONITORING:-true}" = "true" ]; then
    COMPOSE_ARGS+=(--profile monitoring)
  fi
  docker compose "${COMPOSE_ARGS[@]}" -f "$COMPOSE_FILE" down --remove-orphans || {
    echo "[error] docker compose down 失败" >&2
    exit 1
  }
fi
