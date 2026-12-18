#!/usr/bin/env bash
# 一键启动：Docker 中间件 + 本地业务应用（gateway / system / infrabase / admin-web）
# 用法：bash deploy/start-local.sh        （Windows 可双击 start-local.bat）
#       START_WEB=false bash deploy/start-local.sh   只启动后端
#       --no-monitoring  不启动 Prometheus/Grafana/AlertManager（等价 START_MONITORING=false）
#       FORCE_SENTINEL_BUILD=true  强制重新构建 fork 版 Sentinel Dashboard jar
#       APP_XMX=2g       覆盖宿主机应用 JVM 堆上限（默认 1g，也可写在 deploy/.env）
# 停止：bash deploy/stop-local.sh [--down]（Windows 可双击 stop-local.bat）
set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_DIR="$ROOT/deploy"
LOG_DIR="$ENV_DIR/logs"
COMPOSE_FILE="$ENV_DIR/docker-compose.yml"
ENV_FILE="$ENV_DIR/.env"
mkdir -p "$LOG_DIR"

# ---------- 0. 前置校验与 deploy/.env ----------
# 必需命令缺失就直接退出：原来脚本会一路 warn 到底，中间件没起来也照样构建 jar、
# 起三个 JVM，最后还打印 "all started"，排障成本极高。
for cmd in docker java mvn; do
  if ! command -v "$cmd" >/dev/null 2>&1; then
    echo "[error] 缺少命令 $cmd，请安装并加入 PATH 后重试" >&2
    exit 1
  fi
done

# 统一加载 .env：docker compose 会自动读同目录 .env，shell 不会，所以原先
# ${REDIS_PASSWORD:-123456} 这类取值在宿主机应用侧会退回硬编码默认值，与容器口令分叉。
# 逐行 export（不 source，避免执行文件内容），并用 tr -d '\r' 去掉 CRLF 的行尾回车，
# 否则值尾部会挂一个 \r。
# 优先级：外部已显式导出的同名变量 > deploy/.env > 脚本内默认值。
load_env_file() {
  local file="$1" line key preset=""
  [ -f "$file" ] || return 1
  while IFS= read -r line; do
    key="${line%%=*}"
    # 记下外部已有值（不是 .env 的值），加载完再还原
    [ -z "${!key:-}" ] || preset+="$key=${!key}"$'\n'
    export "$line" 2>/dev/null || true
  done < <(tr -d '\r' < "$file" | grep -E '^[A-Za-z_][A-Za-z0-9_]*=' || true)
  while IFS= read -r line; do
    [ -n "$line" ] || continue
    export "$line" 2>/dev/null || true
  done <<< "$preset"
  return 0
}
if ! load_env_file "$ENV_FILE"; then
  echo "[error] 找不到 $ENV_FILE" >&2
  echo "        请先执行：cp deploy/.env.example deploy/.env，再按注释填写口令/命名空间" >&2
  exit 1
fi

# 宿主机应用日志没有轮转，启动前把超过 50MB 的 *.log 截断（简单轮转，避免吃满磁盘）
for log in "$LOG_DIR"/*.log; do
  [ -f "$log" ] || continue
  size="$(wc -c < "$log" 2>/dev/null | tr -d ' ')"
  if [ -n "$size" ] && [ "$size" -gt 52428800 ]; then
    echo "[rotate] $log 已 $((size / 1048576))MB，启动前截断"
    : > "$log"
  fi
done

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
# 读取已存在 jar 的 manifest 版本号（Git Bash 自带 unzip；否则退回 python -I zipfile）
otel_agent_version() {
  local jar="$1"
  if command -v unzip >/dev/null 2>&1; then
    unzip -p "$jar" META-INF/MANIFEST.MF 2>/dev/null | tr -d '\r' \
      | sed -n 's/^Implementation-Version:[[:space:]]*//p' | head -1
  elif command -v python >/dev/null 2>&1; then
    python -I -c 'import re,sys,zipfile
try:
    text = zipfile.ZipFile(sys.argv[1]).read("META-INF/MANIFEST.MF").decode("utf-8", "ignore")
    hit = re.search(r"^Implementation-Version:[ \t]*(.+)$", text, re.M)
    print(hit.group(1).strip() if hit else "")
except Exception:
    print("")' "$jar" 2>/dev/null | head -1
  fi
}

OTEL_JVM_OPTS=""
if [ "$START_MONITORING" = "true" ]; then
  OTEL_JAVAAGENT_VERSION="${OTEL_JAVAAGENT_VERSION:-2.14.0}"
  OTEL_EXPORTER_OTLP_ENDPOINT="${OTEL_EXPORTER_OTLP_ENDPOINT:-http://127.0.0.1:4317}"
  OTEL_AGENT_JAR="$ENV_DIR/otel/opentelemetry-javaagent.jar"
  mkdir -p "$ENV_DIR/otel"
  OTEL_NEED_DOWNLOAD=false
  if [ ! -f "$OTEL_AGENT_JAR" ]; then
    OTEL_NEED_DOWNLOAD=true
  else
    # jar 已存在也要校验版本，否则改了 .env 的版本号会静默沿用旧 agent
    OTEL_LOCAL_VERSION="$(otel_agent_version "$OTEL_AGENT_JAR")"
    if [ -n "$OTEL_LOCAL_VERSION" ] && [ "$OTEL_LOCAL_VERSION" != "$OTEL_JAVAAGENT_VERSION" ]; then
      echo "    javaagent 版本不一致（本地 ${OTEL_LOCAL_VERSION} != 期望 ${OTEL_JAVAAGENT_VERSION}），尝试重新下载 ..."
      OTEL_NEED_DOWNLOAD=true
    fi
  fi
  if [ "$OTEL_NEED_DOWNLOAD" = "true" ]; then
    echo "    downloading opentelemetry-javaagent ${OTEL_JAVAAGENT_VERSION} ..."
    OTEL_TMP_JAR="$OTEL_AGENT_JAR.tmp.$$"
    if timeout 300 curl -fsSL -o "$OTEL_TMP_JAR" \
        "https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/download/v${OTEL_JAVAAGENT_VERSION}/opentelemetry-javaagent.jar"; then
      mv -f "$OTEL_TMP_JAR" "$OTEL_AGENT_JAR"
    else
      rm -f "$OTEL_TMP_JAR" 2>/dev/null || true
      # 链路追踪是可选能力，不能因为它把整套本地部署卡死（内网/GitHub 不可达是常态）
      if [ -f "$OTEL_AGENT_JAR" ]; then
        echo "[warn] javaagent ${OTEL_JAVAAGENT_VERSION} 下载失败，保留旧版 agent 继续启动" >&2
      else
        echo "[warn] opentelemetry-javaagent 下载失败，本次不启用链路追踪" >&2
        echo "       可手工下载该 jar 放到 $OTEL_AGENT_JAR 后重跑脚本" >&2
      fi
    fi
  fi
  if [ -f "$OTEL_AGENT_JAR" ]; then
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
fi

# AlertManager / mysqld-exporter 的配置由模板渲染（两者自身都不展开 ${ENV}）。
# 渲染不再被 envsubst 的存在性整体闸住：Git Bash 的 usr/bin 里没有 envsubst，缺它时用 sed
# 兜底（alertmanager.yml.tpl 只有 ${ALERT_WEBHOOK_URL}、my.cnf.tpl 只有 ${MYSQL_ROOT_PASSWORD}）。
# 值先过 sed_repl 转义，否则口令里出现 \ & 或分隔符 | 时会渲染出错误内容。
sed_repl() {
  printf '%s' "$1" | sed 's/[\\&|]/\\&/g'
}

if [ "$START_MONITORING" = "true" ]; then
  ALERT_TPL="$ENV_DIR/monitoring/alertmanager/alertmanager.yml.tpl"
  ALERT_OUT="$ENV_DIR/monitoring/alertmanager/alertmanager.yml"
  MYSQL_CNF_TPL="$ENV_DIR/monitoring/mysqld-exporter/my.cnf.tpl"
  MYSQL_CNF="$ENV_DIR/monitoring/mysqld-exporter/my.cnf"
  [ -n "${ALERT_WEBHOOK_URL:-}" ] || echo "[warn] .env 未设置 ALERT_WEBHOOK_URL，alertmanager.yml 会被渲染成空地址" >&2
  [ -n "${MYSQL_ROOT_PASSWORD:-}" ] || echo "[warn] .env 未设置 MYSQL_ROOT_PASSWORD，my.cnf 会被渲染成空口令" >&2
  if command -v envsubst >/dev/null 2>&1; then
    export ALERT_WEBHOOK_URL MYSQL_ROOT_PASSWORD
    if [ -f "$ALERT_TPL" ]; then
      # Windows 版 envsubst 输出 CRLF，统一压回 LF，避免 my.cnf 的口令尾部挂一个回车
      envsubst '${ALERT_WEBHOOK_URL}' < "$ALERT_TPL" | tr -d '\r' > "$ALERT_OUT"
    fi
    if [ -f "$MYSQL_CNF_TPL" ]; then
      envsubst '${MYSQL_ROOT_PASSWORD}' < "$MYSQL_CNF_TPL" | tr -d '\r' > "$MYSQL_CNF"
    fi
  else
    echo "[warn] 未找到 envsubst（Git Bash 默认不带），改用 sed 渲染 alertmanager.yml / my.cnf" >&2
    if [ -f "$ALERT_TPL" ]; then
      sed "s|\${ALERT_WEBHOOK_URL}|$(sed_repl "${ALERT_WEBHOOK_URL:-}")|g" "$ALERT_TPL" > "$ALERT_OUT"
    fi
    if [ -f "$MYSQL_CNF_TPL" ]; then
      sed "s|\${MYSQL_ROOT_PASSWORD}|$(sed_repl "${MYSQL_ROOT_PASSWORD:-}")|g" "$MYSQL_CNF_TPL" > "$MYSQL_CNF"
    fi
  fi
fi

PIDS=()
APP_STARTED=()

# 进程组兜底：setsid 让 JVM/dev server 成为新会话首进程，停止时可整组 kill；
# Git Bash 没有 setsid，此时只记录 pid，残留交给 stop-local.sh 的按端口兜底清理。
USE_SETSID=false
if command -v setsid >/dev/null 2>&1; then
  USE_SETSID=true
fi

stop_apps() {
  echo
  # 停止逻辑只在 stop-local.sh 维护一份（它会自己打印进度）；--only 限定本次真正启动的
  # 应用，不去动别人（上一轮残留 / IDE 里跑着）的 pid 文件与端口。
  if [ "${#APP_STARTED[@]}" -gt 0 ]; then
    bash "$ENV_DIR/stop-local.sh" --only "$(IFS=,; echo "${APP_STARTED[*]}")" || true
  else
    echo "[stop] 本次没有启动任何应用"
  fi
  unset WEB_PID
  exit 0
}
trap stop_apps INT TERM

port_listening() {
  (echo > "/dev/tcp/127.0.0.1/$1") >/dev/null 2>&1
}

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
  # 根 pom 的 dev profile 会把 ENC(nacos 口令/解密密钥) 过滤进 sentinel jar，
  # 轮换密钥或改 nacos.namespace 后必须触发 sentinel 重新构建，否则容器里还是旧凭据。
  "$ROOT/pom.xml"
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
[ -f "$SENTINEL_SRC" ] || {
  echo "[error] $SENTINEL_SRC not found，sentinel 镜像无 jar 可 COPY" >&2
  exit 1
}
cp -f "$SENTINEL_SRC" "$ENV_DIR/sentinel/sentinel-dashboard.jar"
docker compose -f "$COMPOSE_FILE" "${COMPOSE_ARGS[@]}" up -d --build || {
  echo "[error] 中间件容器启动失败，终止（不再构建后端、不再拉起本地应用）" >&2
  exit 1
}
# 关键中间件：任一未就绪就没必要继续（原来只 warn，结果是"没报错但功能坏了"）
for spec in "3306:180 MySQL" "6379:120 Redis" "9092:180 Kafka" "8848:180 Nacos" "2379:120 etcd"; do
  port="${spec%%:*}"; rest="${spec#*:}"
  timeout="${rest%% *}"; name="${rest#* }"
  echo -n "    waiting $name ... "
  wait_port "$port" "$timeout" || {
    echo "[error] $name 未就绪（127.0.0.1:$port），终止启动" >&2
    exit 1
  }
done
# 控制台/面板类端口保留 warn：它们不影响业务应用可用性
for spec in "8088:180 Nacos-console" "8080:300 Sentinel"; do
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
echo "    Nacos console: http://127.0.0.1:8088/ (namespace ${NACOS_NAMESPACE_ID:-4944eedd-...})"

# Nacos 命名空间一致性校验：namespace 由 .env/compose 决定，而 jar 里订阅的是 pom 过滤出的
# nacos.namespace；两边不一致时应用走 optional:nacos 静默降级，读不到配置也不报错，极难排障。
NACOS_NS_ID="${NACOS_NAMESPACE_ID:-4944eedd-09a9-44a0-afcb-d94dc67991cc}"
NACOS_NS_LIST="$(curl -s --max-time 10 \
  "http://127.0.0.1:8848/nacos/v3/admin/core/namespace/list" 2>/dev/null || true)"
if printf '%s' "$NACOS_NS_LIST" | grep -q "$NACOS_NS_ID"; then
  echo "[ok]   Nacos 命名空间 ${NACOS_NS_ID} 已存在"
else
  echo "[warn] Nacos 里没有命名空间 ${NACOS_NS_ID}" >&2
  echo "       请确认 deploy/.env 的 NACOS_NAMESPACE_ID 与 pom.xml dev profile 的 nacos.namespace 一致，" >&2
  echo "       并执行 docker compose -f deploy/docker-compose.yml up -d 重跑 nacos-init 建命名空间/发配置" >&2
fi

# ---------- 2. 构建本地应用 ----------
echo "==> [2/3] building backend (mvn -DskipTests package) ..."
mvn -DskipTests -f "$ROOT/pom.xml" package || {
  echo "[error] maven build failed" >&2
  exit 1
}

# 覆盖中间件地址：使本地应用始终连宿主机上映射的容器端口
JVM_OPTS="-Dspring.data.redis.host=127.0.0.1"
# Redis 口令来自 .env（compose 里的 redis 用的也是同一个变量）
JVM_OPTS="$JVM_OPTS -Dspring.data.redis.password=${REDIS_PASSWORD:-123456}"
JVM_OPTS="$JVM_OPTS -Dspring.kafka.bootstrap-servers=127.0.0.1:9092"
JVM_OPTS="$JVM_OPTS -Dinfinite.etcd.endpoints=http://127.0.0.1:2379"
# 显式置空 Nacos 凭据：pom 的 dev profile 把 spring.cloud.nacos.username/password 过滤成了
# ENC(...) 密文，解密后是一对真实用户名，而本地 Nacos 既没建用户也关了鉴权，
# nacos-client 每轮都会去 /nacos/v1/auth/login 换 token 并被拒 403（实测三个应用每秒 1 条 ERROR）。
# 顶层 + config. + discovery. 三组键都要给：SCA 与 nacos-client 各自读的键不同
# （config./discovery. 为空时还会回退到顶层那个共享键）。
# 空值让各客户端跳过登录，配置与规则的读写本来就走免鉴权通道 —— 与 compose 里给
# sentinel / apps 服务置空 NACOS_USERNAME / SPRING_CLOUD_NACOS_*_USERNAME 是同一个处理思路。
JVM_OPTS="$JVM_OPTS -Dspring.cloud.nacos.username= -Dspring.cloud.nacos.password="
JVM_OPTS="$JVM_OPTS -Dspring.cloud.nacos.config.username= -Dspring.cloud.nacos.config.password="
JVM_OPTS="$JVM_OPTS -Dspring.cloud.nacos.discovery.username= -Dspring.cloud.nacos.discovery.password="
# 强制 UTF-8 默认字符集：本机 JDK 17 + zh-CN Windows 实测 file.encoding=GBK，而 SCA 的
# NacosDataParserHandler 用 data.getBytes()（平台默认）把 Nacos 下发的 YAML 转成字节再交给
# SnakeYAML 严格按 UTF-8 解码 —— 含中文的种子配置会直接抛 MalformedInputException，
# 那份配置的属性被整份丢弃（实测 infinite-gateway.yml 的路由因此丢失）。
# 容器侧同样受影响，compose 的 x-app-environment 里也带了这个参数。
JVM_OPTS="$JVM_OPTS -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8"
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
# 显式堆上限：宿主机还要跑 Docker VM（约 8GB）与浏览器，不给 -Xmx 时 JVM 按物理内存 1/4 起步，
# 三个应用叠加容易被 OOM 后反复重启
JVM_OPTS="$JVM_OPTS -Xmx${APP_XMX:-1g}"
# ENC(...) 解密密钥：从 .env 注入，摆脱"必须先改本机 JDK java.security"这种隐性前置
if [ -n "${INFINITE_ENCRYPT_PASSWORD:-}" ]; then
  export INFINITE_ENCRYPT_PASSWORD
  JVM_OPTS="$JVM_OPTS -Dinfinite.encrypt.password=${INFINITE_ENCRYPT_PASSWORD}"
else
  echo "[warn] .env 未设置 INFINITE_ENCRYPT_PASSWORD，ENC(...) 解密将依赖本机 JDK java.security 中的 infinite.encrypt.password" >&2
fi
# 链路追踪 javaagent（监控栈启用时）
JVM_OPTS="$JVM_OPTS $OTEL_JVM_OPTS"

# 应用端口映射（stop-local.sh 里有同一份，改动需同步）
app_port() {
  case "$1" in
    gateway)   echo 9000 ;;
    system)    echo 9001 ;;
    infrabase) echo 9999 ;;
    admin-web) echo 5173 ;;
    *)         echo "" ;;
  esac
}

# 幂等检查：pid 文件里的进程还活着，或目标端口已被监听 → 已在运行，跳过启动。
# 否则重复执行脚本会覆盖 pid 文件，旧实例变成 stop 不掉的孤儿。
already_running() {
  # 注意：不要把 pidfile 与 name 写在同一条 local 里，bash 会先展开所有词，
  # 此时 name 还是外部（动态）作用域的值，set -u 下直接报 unbound variable
  local name="$1"
  local pidfile="$LOG_DIR/$name.pid"
  local raw="" pid="" port
  port="$(app_port "$name")"
  if [ -f "$pidfile" ]; then
    raw="$(tr -d '\r\n' < "$pidfile")"
    pid="${raw#pg:}"
    if [ -n "$pid" ] && kill -0 "$pid" 2>/dev/null; then
      echo "    $name 已在运行（pid $pid），跳过；需要重启请先执行 bash deploy/stop-local.sh"
      return 0
    fi
  fi
  if [ -n "$port" ] && port_listening "$port"; then
    echo "    $name 的端口 $port 已被监听（上一轮残留或 IDE 里启动），跳过；需要释放请执行 bash deploy/stop-local.sh"
    return 0
  fi
  return 1
}

run_app() {
  local name="$1" jar="$2"
  local extra="${3:-}"
  if [ ! -f "$jar" ]; then
    echo "[error] $jar not found, skip $name" >&2
    return 1
  fi
  already_running "$name" && return 0
  echo "    starting $name -> $jar"
  # JVM_OPTS/extra 故意不加引号展开：参数里没有空格，保持与原有写法一致
  if [ "$USE_SETSID" = "true" ]; then
    setsid java $JVM_OPTS "-Dotel.service.name=infinite-$name" $extra -jar "$jar" > "$LOG_DIR/$name.log" 2>&1 &
  else
    nohup java $JVM_OPTS "-Dotel.service.name=infinite-$name" $extra -jar "$jar" > "$LOG_DIR/$name.log" 2>&1 &
  fi
  local pid=$!
  # pg: 前缀告诉 stop-local.sh 这个 pid 是进程组首进程，可以整组 kill
  if [ "$USE_SETSID" = "true" ]; then
    echo "pg:$pid" > "$LOG_DIR/$name.pid"
  else
    echo "$pid" > "$LOG_DIR/$name.pid"
  fi
  PIDS+=("$pid")
  APP_STARTED+=("$name")
}

# ---------- 3. 拉起本地应用 ----------
echo "==> [3/3] starting local apps ..."
SYSTEM_JAR="$ROOT/infinite-system/infinite-system-biz/target/infinite-system-biz-execute.jar"
[ -f "$SYSTEM_JAR" ] || SYSTEM_JAR="$ROOT/infinite-system/infinite-system-biz/target/infinite-system-biz.jar"
run_app system "$SYSTEM_JAR"

INFRA_JAR="$ROOT/infinite-infrabase/infinite-infrabase-biz/target/infinite-infrabase-biz-execute.jar"
[ -f "$INFRA_JAR" ] || INFRA_JAR="$ROOT/infinite-infrabase/infinite-infrabase-biz/target/infinite-infrabase-biz.jar"
# system 与 infrabase 默认都占用 Dubbo 20880，本地同时启动需错开
run_app infrabase "$INFRA_JAR" "-Ddubbo.protocol.port=20881"

# gateway 必须最后起：StartupDependencyCheck 在启动早期探测 jwks-uri（system 的 9001），
# system 未就绪时 gateway 会被阻塞退出，而 run_app 不重试。先等 9001 监听再拉 gateway。
wait_port 9001 180 || echo "[warn] system 未监听 9001，gateway 会被 [startup-check] 阻塞"
run_app gateway "$ROOT/infinite-gateway/target/infinite-gateway.jar"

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
    if already_running admin-web; then
      :
    else
      if [ "$USE_SETSID" = "true" ]; then
        setsid sh -c "cd '$ROOT/infinite-admin-web' && exec $PNPM run dev:server" > "$LOG_DIR/admin-web.log" 2>&1 &
      else
        (cd "$ROOT/infinite-admin-web" && nohup $PNPM run dev:server > "$LOG_DIR/admin-web.log" 2>&1) &
      fi
      WEB_PID=$!
      if [ "$USE_SETSID" = "true" ]; then
        echo "pg:$WEB_PID" > "$LOG_DIR/admin-web.pid"
      else
        echo "$WEB_PID" > "$LOG_DIR/admin-web.pid"
      fi
      PIDS+=("$WEB_PID")
      APP_STARTED+=(admin-web)
      echo "    starting admin-web (pid $WEB_PID)"
    fi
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
