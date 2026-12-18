#!/usr/bin/env bash
# 重置本地部署的容器状态：docker compose down -v（删容器 + 删本项目全部命名卷）
#
# 什么时候必须跑它（审计实测的两条"改了不生效"路径）：
#   1) 改了建表 SQL（rbac_tables / rbac_init_data / sys_tables / infra_script）——
#      MySQL 的 /docker-entrypoint-initdb.d 只在空数据卷上执行，mysql-data 卷还在就永远不会补表；
#   2) 改了 deploy/.env 里的 MYSQL_ROOT_PASSWORD / REDIS_PASSWORD / NACOS_NAMESPACE_ID ——
#      老卷里仍是旧口令，compose 的 healthcheck 却用新口令去连旧库，mysql 从此永久 unhealthy，
#      mysqld-exporter 连带起不来；而 3306 端口照常监听、start-local.sh 的 wait_port 也通过，
#      整套表现为"没报错但功能坏了"。换命名空间后 Nacos 里的种子配置同样对不上。
#   3) 想彻底清掉监控历史（Prometheus 时序 / Tempo 链路 / Grafana 账号与面板）时也是它。
#
# 不必重置的情况：db/schema/ 下的脚本（如 cache_tables.sql）会被应用启动时的自动建表
#   （infinite.mybatis.sql.enabled + schema-locations）幂等执行，起一次应用即可补表。
#
# 用法：bash deploy/reset-local.sh           交互确认后执行
#       bash deploy/reset-local.sh --yes     跳过确认（供脚本/CI 调用）
#       bash deploy/reset-local.sh --help    看本段说明
#
# 会删掉的数据（不可恢复，均为 infinite-dev 项目下的命名卷）：
#   mysql-data / redis-data / kafka-data / nacos-data / nacos-logs / etcd-data /
#   prometheus-data / alertmanager-data / grafana-data / tempo-data
# 不会碰：本地镜像、bind mount 的配置文件（deploy/nacos/*.properties、deploy/monitoring/**）、
#   宿主机 deploy/logs/ 下的应用日志与 pid 文件
set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_DIR="$ROOT/deploy"
COMPOSE_FILE="$ENV_DIR/docker-compose.yml"

usage() {
  cat <<'EOF'
用法：bash deploy/reset-local.sh [--yes]
       --yes/-y   跳过交互确认（会直接删掉 mysql/redis/kafka/nacos/监控的全部本地数据卷）
       --help/-h  显示本说明
说明：等价于 docker compose -f deploy/docker-compose.yml --profile monitoring --profile apps \
      down -v --remove-orphans，随后需要重新 bash deploy/start-local.sh 建栈。
EOF
}

ASSUME_YES=false
while [ $# -gt 0 ]; do
  case "$1" in
    -y|--yes) ASSUME_YES=true ;;
    -h|--help) usage; exit 0 ;;
    *) echo "[warn] 忽略未知参数 $1" >&2 ;;
  esac
  shift
done

if ! command -v docker >/dev/null 2>&1; then
  echo "[error] 未找到 docker，无法执行 compose down" >&2
  exit 1
fi
# down 也要连 daemon：daemon 没起来时先给一句人话，而不是让 compose 抛底层 socket 错误
if ! docker info >/dev/null 2>&1; then
  echo "[error] docker daemon 未运行或当前用户无权限，请先启动 Docker Desktop/Kiri 再重试" >&2
  exit 1
fi
if [ ! -f "$COMPOSE_FILE" ]; then
  echo "[error] 找不到 $COMPOSE_FILE" >&2
  exit 1
fi

if [ "$ASSUME_YES" != "true" ]; then
  # 非交互终端（管道、CI）下 read 会直接拿到 EOF 而误判成"取消"，也可能被上游脚本喂进意外输入，
  # 这种场景要求显式 --yes，宁可拒绝执行也不要把破坏性操作交给没人看的 stdin
  if [ ! -t 0 ]; then
    echo "[error] 标准输入不是交互终端，无法确认；确实要重置请加 --yes" >&2
    exit 1
  fi
  cat >&2 <<'EOF'
[reset] 即将执行 docker compose down -v --remove-orphans（含 monitoring 与 apps profile）。
        下面这些本地数据会被删除且不可恢复：
          - MySQL：infinite 库与全部业务表（用户/角色/菜单/缓存监控等）
          - Redis：AOF 持久化的缓存与会话
          - Kafka：消息数据与消费位点（含 __consumer_offsets）
          - Nacos：dev 命名空间、全部种子配置与 Sentinel 规则、内嵌 Derby
          - etcd：雪花 ID 协调器状态
          - 监控：Prometheus 时序、Alertmanager 静默、Grafana 账号/面板、Tempo 链路
        镜像、bind mount 的配置文件、deploy/logs/ 下的宿主机应用日志不受影响。
        重置后请执行 bash deploy/start-local.sh 重新建栈（空卷上会重跑 initdb 与 nacos-init）。
EOF
  read -r -p "[reset] 输入 yes 确认清空以上全部本地数据（其它任意输入取消）: " answer
  if [ "$answer" != "yes" ]; then
    echo "[reset] 已取消，未做任何改动"
    exit 0
  fi
fi

# 宿主机应用连着即将消失的 mysql/redis 只会刷错误日志，先停干净；
# 停应用失败不该阻断重置（进程可能本就不存在），所以只 warn
if [ -f "$ENV_DIR/stop-local.sh" ]; then
  echo "[reset] 先停宿主机应用（stop-local.sh）..."
  bash "$ENV_DIR/stop-local.sh" || echo "[warn] stop-local.sh 返回非 0，忽略并继续重置"
fi

# compose 在解析阶段就会对 nacos 服务的 ${NACOS_AUTH_TOKEN:?...} 求值，缺 .env 时连 down 都会报错。
# 重置本身用不到真实 token（容器即将被删），给个占位值兜底：shell 环境变量优先级高于 deploy/.env，
# 已有 .env 时这样覆盖对 down 无任何副作用。
export NACOS_AUTH_TOKEN="${NACOS_AUTH_TOKEN:-reset-local-placeholder}"

echo "[reset] docker compose down -v（含 monitoring / apps profile，移除孤儿容器）..."
docker compose -f "$COMPOSE_FILE" --profile monitoring --profile apps down -v --remove-orphans || {
  echo "[error] docker compose down -v 失败，请按上面的输出处理后再重试" >&2
  exit 1
}

echo "[reset] 完成：容器与本项目全部命名卷已删除"
echo "[reset] 下一步：bash deploy/start-local.sh"
