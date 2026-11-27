#!/usr/bin/env bash
# 一键启动：Docker 中间件 + 本地业务应用（gateway / system / infrabase / admin-web）
# 用法：bash deploy/start-local.sh        （Windows 可双击 start-local.bat）
#       START_WEB=false bash deploy/start-local.sh   只启动后端
#       --no-monitoring  不启动 Prometheus/Grafana/AlertManager（等价 START_MONITORING=false）
#       FORCE_SENTINEL_BUILD=true  强制重新构建 fork 版 Sentinel Dashboard jar
set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_DIR="$ROOT/deploy"
LOG_DIR="$ENV_DIR/logs"
COMPOSE_FILE="$ENV_DIR/docker-compose.yml"
mkdir -p "$LOG_DIR"

# 监控栈默认随脚本启动；--no-monitoring 或 START_MONITORING=false 可关闭
START_MONITORING="${START_MONITORING:-true}"
for arg in "$@"; do
  case "$arg" in
    --no-monitoring) START_MONITORING=false ;;
  esac
done
COMPOSE_ARGS=()
if [ "$START_MONITORING" = "true" ]; then
  COMPOSE_ARGS+=(--profile monitoring)
fi

# ---------- OpenTelemetry javaagent（链路追踪） ----------
OTEL_JVM_OPTS=""
if [ "$START_MONITORING" = "true" ]; then
  OTEL_JAVAAGENT_VERSION="${OTEL_JAVAAGENT_VERSION:-$(sed -n 's/^OTEL_JAVAAGENT_VERSION=//p' "$ENV_DIR/.env" 2>/dev/null | head -1)}"
  OTEL_EXPORTER_OTLP_ENDPOINT="${OTEL_EXPORTER_OTLP_ENDPOINT:-$(sed -n 's/^OTEL_EXPORTER_OTLP_ENDPOINT=//p' "$ENV_DIR/.env" 2>/dev/null | head -1)}"
  OTEL_JAVAAGENT_VERSION="${OTEL_JAVAAGENT_VERSION:-2.14.0}"
  OTEL_EXPORTER_OTLP_ENDPOINT="${OTEL_EXPORTER_OTLP_ENDPOINT:-http://127.0.0.1:4317}"
  OTEL_AGENT_JAR="$ENV_DIR/otel/opentelemetry-javaagent.jar"
  mkdir -p "$ENV_DIR/otel"
  if [ ! -f "$OTEL_AGENT_JAR" ]; then
    echo "    downloading opentelemetry-javaagent ${OTEL_JAVAAGENT_VERSION} ..."
    if ! timeout 300 curl -fsSL -o "$OTEL_AGENT_JAR" \
        "https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/download/v${OTEL_JAVAAGENT_VERSION}/opentelemetry-javaagent.jar"; then
      echo "[error] failed to download opentelemetry-javaagent" >&2
      exit 1
    fi
  fi
  OTEL_JVM_OPTS="-javaagent:$OTEL_AGENT_JAR"
  OTEL_JVM_OPTS="$OTEL_JVM_OPTS -Dotel.exporter.otlp.endpoint=$OTEL_EXPORTER_OTLP_ENDPOINT"
  # agent 2.x 默认协议是 http/protobuf(4318)，这里显式指定 gRPC(4317)
  OTEL_JVM_OPTS="$OTEL_JVM_OPTS -Dotel.exporter.otlp.protocol=grpc"
  OTEL_JVM_OPTS="$OTEL_JVM_OPTS -Dotel.propagators=tracecontext,baggage"
  OTEL_JVM_OPTS="$OTEL_JVM_OPTS -Dotel.traces.sampler=parentbased_traceidratio -Dotel.traces.sampler.arg=1.0"
  OTEL_JVM_OPTS="$OTEL_JVM_OPTS -Dotel.instrumentation.logback-mdc.enabled=true"
  OTEL_JVM_OPTS="$OTEL_JVM_OPTS -Dotel.resource.attributes=deployment.environment=dev"
  # collector 只配了 traces pipeline，关闭 agent 的 logs/metrics 导出避免 UNIMPLEMENTED 报错
  OTEL_JVM_OPTS="$OTEL_JVM_OPTS -Dotel.logs.exporter=none -Dotel.metrics.exporter=none"
fi

# AlertManager 用 envsubst 从模板渲染（AlertManager 自身不展开 ${ENV}）
ALERT_TPL="$ENV_DIR/monitoring/alertmanager/alertmanager.yml.tpl"
ALERT_OUT="$ENV_DIR/monitoring/alertmanager/alertmanager.yml"
if [ "$START_MONITORING" = "true" ] && command -v envsubst >/dev/null 2>&1; then
  # 仅从 .env 读取变量（compose 会自行加载 .env，但 shell 不会）
  ALERT_WEBHOOK_URL="${ALERT_WEBHOOK_URL:-$(sed -n 's/^ALERT_WEBHOOK_URL=//p' "$ENV_DIR/.env" 2>/dev/null | head -1)}"
  MYSQL_ROOT_PASSWORD="${MYSQL_ROOT_PASSWORD:-$(sed -n 's/^MYSQL_ROOT_PASSWORD=//p' "$ENV_DIR/.env" 2>/dev/null | head -1)}"
  export ALERT_WEBHOOK_URL MYSQL_ROOT_PASSWORD
  if [ -f "$ALERT_TPL" ]; then
    envsubst '${ALERT_WEBHOOK_URL}' < "$ALERT_TPL" > "$ALERT_OUT"
  fi
  MYSQL_CNF_TPL="$ENV_DIR/monitoring/mysqld-exporter/my.cnf.tpl"
  MYSQL_CNF="$ENV_DIR/monitoring/mysqld-exporter/my.cnf"
  if [ -f "$MYSQL_CNF_TPL" ]; then
    envsubst '${MYSQL_ROOT_PASSWORD}' < "$MYSQL_CNF_TPL" > "$MYSQL_CNF"
  fi
fi

PIDS=()
APP_NAMES=()

stop_apps() {
  echo
  echo "[stop] stopping local apps ..."
  for name in "${APP_NAMES[@]}"; do
    pidfile="$LOG_DIR/$name.pid"
    if [ -f "$pidfile" ]; then
      pid="$(cat "$pidfile")"
      kill "$pid" 2>/dev/null && echo "[stop] $name (pid $pid) stopped" || true
      rm -f "$pidfile"
    fi
  done
  if [ -f "$LOG_DIR/admin-web.pid" ]; then
    pid="$(cat "$LOG_DIR/admin-web.pid")"
    kill "$pid" 2>/dev/null || true
    rm -f "$LOG_DIR/admin-web.pid"
  fi
  unset WEB_PID
  exit 0
}
trap stop_apps INT TERM

wait_port() {
  local port="$1" timeout="${2:-120}" i=0
  while ! (echo > "/dev/tcp/127.0.0.1/$port") >/dev/null 2>&1; do
    i=$((i + 2))
    if [ "$i" -ge "$timeout" ]; then
      echo "[error] port $port not open within ${timeout}s" >&2
      return 1
    fi
    sleep 2
  done
  echo "[ok] 127.0.0.1:$port is ready"
}

# ---------- 1. 启动中间件 ----------
echo "==> [1/3] starting middleware with docker compose ..."
SENTINEL_SRC="$ROOT/infinite-sentinel/sentinel-dashboard/target/sentinel-dashboard.jar"
SENTINEL_WATCH=(
  "$ROOT/infinite-sentinel/pom.xml"
  "$ROOT/infinite-sentinel/sentinel-dashboard/pom.xml"
  "$ROOT/infinite-sentinel/sentinel-dashboard/src/main/java"
  "$ROOT/infinite-sentinel/sentinel-dashboard/src/main/resources"
  "$ROOT/infinite-sentinel/sentinel-dashboard/src/main/webapp"
)
need_sentinel_build() {
  [ "${FORCE_SENTINEL_BUILD:-false}" = "true" ] && return 0
  [ ! -f "$SENTINEL_SRC" ] && return 0
  for p in "${SENTINEL_WATCH[@]}"; do
    [ -e "$p" ] || continue
    if [ -f "$p" ]; then
      [ "$p" -nt "$SENTINEL_SRC" ] && return 0
    elif find "$p" -type f -not -path '*/node_modules/*' -newer "$SENTINEL_SRC" -print -quit | grep -q .; then
      return 0
    fi
  done
  return 1
}
if need_sentinel_build; then
  echo "    building sentinel-dashboard jar ..."
  mvn -q -DskipTests -f "$ROOT/infinite-sentinel/pom.xml" package || {
    echo "[error] sentinel build failed" >&2
    exit 1
  }
fi
cp -f "$SENTINEL_SRC" "$ENV_DIR/sentinel/sentinel-dashboard.jar"
docker compose -f "$COMPOSE_FILE" "${COMPOSE_ARGS[@]}" up -d --build
for spec in "3306:180 MySQL" "6379:120 Redis" "9092:180 Kafka" "8848:180 Nacos" "8088:180 Nacos-console" "2379:120 etcd" "8080:300 Sentinel"; do
  port="${spec%%:*}"; rest="${spec#*:}"
  timeout="${rest%% *}"; name="${rest#* }"
  echo -n "    waiting $name ... "
  wait_port "$port" "$timeout" || echo "[warn] $name not ready, app startup may fail"
done
if [ "$START_MONITORING" = "true" ]; then
  for spec in "9090:120 Prometheus" "3000:120 Grafana" "9093:120 AlertManager" \
              "9100:120 NodeExporter" "9104:120 MysqlExporter" "9121:120 RedisExporter" "9308:120 KafkaExporter" \
              "4317:120 OTelCollector-gRPC" "4318:120 OTelCollector-HTTP" \
              "13133:120 OTelCollector-health" "3200:120 Tempo"; do
    port="${spec%%:*}"; rest="${spec#*:}"
    timeout="${rest%% *}"; name="${rest#* }"
    echo -n "    waiting $name ... "
    wait_port "$port" "$timeout" || echo "[warn] $name not ready"
  done
fi
echo "    Nacos console: http://127.0.0.1:8088/ (namespace 4944eedd-...)"

# ---------- 2. 构建本地应用 ----------
echo "==> [2/3] building backend (mvn -DskipTests package) ..."
mvn -DskipTests -f "$ROOT/pom.xml" package || {
  echo "[error] maven build failed" >&2
  exit 1
}

# 覆盖中间件地址：使本地应用始终连宿主机上映射的容器端口
JVM_OPTS="-Dspring.data.redis.host=127.0.0.1"
# 本地 Nacos 未上传 infinite-microservice.yml，Redis 密码需在本地显式给出
JVM_OPTS="$JVM_OPTS -Dspring.data.redis.password=${REDIS_PASSWORD:-123456}"
JVM_OPTS="$JVM_OPTS -Dspring.kafka.bootstrap-servers=127.0.0.1:9092"
JVM_OPTS="$JVM_OPTS -Dinfinite.etcd.endpoints=http://127.0.0.1:2379"
# 本地 Nacos 未上传 infinite-microservice.yml，显式开启 etcd 协调器与雪花 ID
JVM_OPTS="$JVM_OPTS -Dinfinite.etcd.enable=true"
JVM_OPTS="$JVM_OPTS -Dinfinite.id.coordinator.type=etcd"
# KafkaOperations Bean（infinite.kafka.enabled 同样来自未上传的 Nacos 共享配置）
JVM_OPTS="$JVM_OPTS -Dinfinite.kafka.enabled=true"
# 本地未部署远程缓存构建器，关闭文件上传避免 fileUploadCache 初始化失败
JVM_OPTS="$JVM_OPTS -Dinfinite.file.enable=false"
JVM_OPTS="$JVM_OPTS -Dspring.cloud.sentinel.transport.dashboard=127.0.0.1:8080"
# 暴露 Prometheus 端点（原配置来自 Nacos 共享的 infinite-common.yml，本地未上传）
JVM_OPTS="$JVM_OPTS -Dmanagement.endpoints.web.exposure.include=health,info,prometheus,metrics,gateway"
JVM_OPTS="$JVM_OPTS -Dmanagement.prometheus.metrics.export.enabled=true"
JVM_OPTS="$JVM_OPTS -Dmanagement.endpoint.prometheus.access=unrestricted"
JVM_OPTS="$JVM_OPTS -Dmanagement.endpoint.health.show-details=always"
# 租户过滤器默认拦截所有请求，放行 actuator 供 Prometheus 抓取
JVM_OPTS="$JVM_OPTS -Dinfinite.tenant.ignore-urls[0]=/actuator/prometheus -Dinfinite.tenant.ignore-urls[1]=/actuator/health"
# 链路追踪 javaagent（监控栈启用时）
JVM_OPTS="$JVM_OPTS $OTEL_JVM_OPTS"

run_app() {
  local name="$1" jar="$2"
  local extra="${3:-}"
  if [ ! -f "$jar" ]; then
    echo "[error] $jar not found, skip $name" >&2
    return 1
  fi
  echo "    starting $name -> $jar"
  nohup java $JVM_OPTS "-Dotel.service.name=infinite-$name" $extra -jar "$jar" > "$LOG_DIR/$name.log" 2>&1 &
  local pid=$!
  echo "$pid" > "$LOG_DIR/$name.pid"
  PIDS+=("$pid")
  APP_NAMES+=("$name")
}

# ---------- 3. 拉起本地应用 ----------
echo "==> [3/3] starting local apps ..."
run_app gateway "$ROOT/infinite-gateway/target/infinite-gateway.jar"

SYSTEM_JAR="$ROOT/infinite-system/infinite-system-biz/target/infinite-system-biz-execute.jar"
[ -f "$SYSTEM_JAR" ] || SYSTEM_JAR="$ROOT/infinite-system/infinite-system-biz/target/infinite-system-biz.jar"
run_app system "$SYSTEM_JAR"

INFRA_JAR="$ROOT/infinite-infrabase/infinite-infrabase-biz/target/infinite-infrabase-biz-execute.jar"
[ -f "$INFRA_JAR" ] || INFRA_JAR="$ROOT/infinite-infrabase/infinite-infrabase-biz/target/infinite-infrabase-biz.jar"
# system 与 infrabase 默认都占用 Dubbo 20880，本地同时启动需错开
run_app infrabase "$INFRA_JAR" "-Ddubbo.protocol.port=20881"

WEB_PID=""
if [ "${START_WEB:-true}" = "true" ]; then
  if command -v pnpm >/dev/null 2>&1; then
    PNPM="pnpm"
  elif command -v corepack >/dev/null 2>&1; then
    PNPM="corepack pnpm"
  else
    PNPM=""
    echo "[warn] pnpm/corepack not found, skip admin-web"
  fi
  if [ -n "$PNPM" ]; then
    (cd "$ROOT/infinite-admin-web" && nohup $PNPM run dev:server > "$LOG_DIR/admin-web.log" 2>&1) &
    WEB_PID=$!
    echo "$WEB_PID" > "$LOG_DIR/admin-web.pid"
    echo "    starting admin-web (pid $WEB_PID)"
  fi
fi

MONITOR_URLS=""
if [ "$START_MONITORING" = "true" ]; then
  MONITOR_URLS="   prometheus   http://127.0.0.1:9090
   grafana      http://127.0.0.1:3000  (admin / ${GRAFANA_ADMIN_PASSWORD:-admin123456}; Explore -> Tempo)
   alertmanager http://127.0.0.1:9093
   tempo        http://127.0.0.1:3200
   otel-collector health http://127.0.0.1:13133/
"
fi
cat <<EOF

============================================================
 all started. logs: $LOG_DIR
   gateway      http://127.0.0.1:9000
   system       http://127.0.0.1:9001
   infrabase    http://127.0.0.1:9999
   admin-web    http://127.0.0.1:5173
   sentinel     http://127.0.0.1:8080
   nacos        http://127.0.0.1:8088/
$MONITOR_URLS press Ctrl+C to stop local apps (middleware keeps running)
============================================================
EOF

wait "${PIDS[@]}" 2>/dev/null || true
