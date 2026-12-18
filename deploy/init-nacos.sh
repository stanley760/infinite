#!/bin/sh
set -eu

NACOS_ADDR="${NACOS_ADDR:-http://nacos:8848}"
NAMESPACE_ID="${NACOS_NAMESPACE_ID:-4944eedd-09a9-44a0-afcb-d94dc67991cc}"
NAMESPACE_NAME="${NACOS_NAMESPACE_NAME:-dev}"

echo "[nacos-init] waiting for Nacos at $NACOS_ADDR ..."
i=0
# /nacos/ 首页在 2.x / 3.x 都返回 200，作为就绪判断（3.x 已移除 v1 console health 端点）
until curl -fsS "$NACOS_ADDR/nacos/" >/dev/null 2>&1; do
  i=$((i + 1))
  if [ "$i" -ge 90 ]; then
    echo "[nacos-init] Nacos not ready in 180s, abort." >&2
    exit 1
  fi
  sleep 2
done

# Nacos 3.x 把 console/v1 API 迁移到 v3/admin；2.x 仍用 v1/console。
# 通过探测 v3 端点判断服务端版本。
if curl -s "$NACOS_ADDR/nacos/v3/admin/core/namespace/list" 2>/dev/null | grep -q '"code":0'; then
  NAMESPACE_LIST_API="$NACOS_ADDR/nacos/v3/admin/core/namespace/list"
  NAMESPACE_CREATE_API="$NACOS_ADDR/nacos/v3/admin/core/namespace"
  V3=1
else
  NAMESPACE_LIST_API="$NACOS_ADDR/nacos/v1/console/namespaces"
  NAMESPACE_CREATE_API="$NACOS_ADDR/nacos/v1/console/namespaces"
  V3=0
fi
echo "[nacos-init] Nacos API: $([ "$V3" = "1" ] && echo v3 || echo v1)"

NAMESPACES="$(curl -s "$NAMESPACE_LIST_API")"
if printf '%s' "$NAMESPACES" | grep -q "$NAMESPACE_ID"; then
  echo "[nacos-init] namespace $NAMESPACE_ID already exists."
else
  echo "[nacos-init] creating namespace $NAMESPACE_ID ($NAMESPACE_NAME) ..."
  # 3.x 用 namespaceId/namespaceName/namespaceDesc；2.x 用 customNamespaceId/namespaceName/namespaceDesc
  if [ "$V3" = "1" ]; then
    curl -fsS -X POST "$NAMESPACE_CREATE_API" \
      --data-urlencode "namespaceId=$NAMESPACE_ID" \
      --data-urlencode "namespaceName=$NAMESPACE_NAME" \
      --data-urlencode "namespaceDesc=created by deploy init" >/dev/null
  else
    curl -fsS -X POST "$NAMESPACE_CREATE_API" \
      --data-urlencode "customNamespaceId=$NAMESPACE_ID" \
      --data-urlencode "namespaceName=$NAMESPACE_NAME" \
      --data-urlencode "namespaceDesc=created by deploy init" >/dev/null
  fi
fi

# 发布前校验种子文件是合法 UTF-8。
# 本容器是精简的 curl 镜像（没有 iconv/file），所以用 od 取字节 + awk 做最小结构校验：
# 只判断"首字节 + 续字节数目"，足以识别 GBK/ANSI 文本（如 0xD6 0xD0：0xD6 是合法二字节首字节，
# 但 0xD0 不在 0x80-0xBF 续字节区间 → 判为非法）。工具缺失时跳过校验，绝不阻断发布。
is_utf8() {
  file="$1"
  command -v od >/dev/null 2>&1 || return 0
  command -v awk >/dev/null 2>&1 || return 0
  od -An -v -tu1 "$file" | awk '
    {
      for (i = 1; i <= NF; i++) {
        b = $i + 0
        if (need > 0) {                       # 正在等续字节（0x80-0xBF）
          if (b < 128 || b > 191) { bad = 1; exit }
          need--
          continue
        }
        if (b < 128) continue                 # ASCII
        if (b >= 194 && b <= 223) need = 1    # 二字节首字节（192/193 是 overlong，视为非法）
        else if (b >= 224 && b <= 239) need = 2
        else if (b >= 240 && b <= 244) need = 3
        else { bad = 1; exit }                # 0x80-0xC1 游离续字节 / 0xF5-0xFF 非法首字节
      }
    }
    END { if (bad || need > 0) exit 1; exit 0 }'
}

# 首次启动把项目内模板发布到 Nacos，避免应用因缺少共享配置而启动失败。
# 已存在则不覆盖，保留使用者在 Nacos 控制台的修改。
publish_config() {
  data_id="$1"
  group="$2"
  type="$3"
  file="$4"
  # 种子文件缺失（通常是 compose 里的挂载漏写或路径改了）必须可见，不能静默跳过
  if [ ! -f "$file" ]; then
    echo "[nacos-init] [warn] seed file $file not found, skip publishing $data_id (group=$group)" >&2
    return 0
  fi
  # 不存在的配置返回 "config data not exist"（v1/cs/configs 在 3.x 兼容模式下仍可用）
  if curl -s "$NACOS_ADDR/nacos/v1/cs/configs?dataId=$data_id&group=$group&tenant=$NAMESPACE_ID" 2>/dev/null | grep -q 'config data not exist'; then
    echo "[nacos-init] publishing $data_id (group=$group)"
    # 原样发布种子内容。
    # 这里以前写的是 tr -d '\200-\377' < "$file"，意图是"规避 GBK 检出导致的非法 UTF-8"，
    # 代价是把仓库里合法的 UTF-8 也一起毁掉：实测 Nacos 上的 infinite-system.yml 比源文件少
    # 47 个中文字符（注释只剩 "# : (3s) 30s-60s" 这种骨架），配置值里一旦写中文会被静默截断。
    # 编码是否合法改由下面的 is_utf8 只做检查、不做改写：非法时打 warn 提醒去修源文件，
    # 但仍然按原样发布（宁可有乱码注释，也不要悄悄丢内容 —— 内容差异比注释乱码更难排查）。
    if ! is_utf8 "$file"; then
      echo "[nacos-init] [warn] $file 不是合法 UTF-8（多为 git core.autocrlf 之外被 GBK 工具改写过），" >&2
      echo "                   仍按原样发布，请到 Nacos 控制台确认中文是否需要修源文件" >&2
    fi
    cp -f "$file" /tmp/nacos-seed-content
    # 本地补充：雪花 ID 用 etcd、启用 Kafka 消息 Bean。
    # 直接 append 到 infinite 块末尾（同缩进、不新增顶层 key），避免 YAML 重复键。
    if [ "$data_id" = "infinite-microservice.yml" ]; then
      # 同时把硬编码的远端 Redis 地址改为本地容器映射端口
      sed -i 's/192\.168\.215\.2/127.0.0.1/g' /tmp/nacos-seed-content
      cat >> /tmp/nacos-seed-content <<'EOF'
  id:
    coordinator:
      type: etcd
  kafka:
    enabled: true
EOF
    fi
    curl -fsS -X POST "$NACOS_ADDR/nacos/v1/cs/configs" \
      --data-urlencode "dataId=$data_id" \
      --data-urlencode "group=$group" \
      --data-urlencode "tenant=$NAMESPACE_ID" \
      --data-urlencode "type=$type" \
      --data-urlencode "content@/tmp/nacos-seed-content" >/dev/null
  else
    echo "[nacos-init] $data_id already exists, skip."
  fi
}

publish_config infinite-common.yml DEFAULT_GROUP yaml /seed/infinite-common.yml
publish_config infinite-microservice.yml DEFAULT_GROUP yaml /seed/infinite-microservice.yml
# 注意：dataId 必须与客户端约定一致（不带 .json 后缀），
# 网关订阅 ${spring.application.name}-gw-flow-rules / -gw-api-rules，RPC starter 订阅 -flow-rules / -degrade-rules
publish_config infinite-gateway-gw-flow-rules SENTINEL_GROUP json /seed/infinite-gateway-gw-flow-rules.json
publish_config infinite-gateway-gw-api-rules SENTINEL_GROUP json /seed/infinite-gateway-gw-api-rules.json
publish_config infinite-system-degrade-rules SENTINEL_GROUP json /seed/infinite-system-degrade-rules.json
# 不发布 infinite-system-flow-rules：仓库里没有真实的 system 限流种子。
# 此前这里误用降级规则文件充当 flow-rules（降级 JSON 会被 Sentinel 按 FlowRule 解析，
# 变成 count=0.5 的限流规则）；宁缺毋错，等真有新种子时再补文件 + compose 挂载 + 一行 publish_config。
# 应用级配置（dev profile 通过 optional:nacos:${spring.application.name}.yml 导入，含网关路由）
publish_config infinite-gateway.yml DEFAULT_GROUP yaml /seed/infinite-gateway.yml
publish_config infinite-system.yml DEFAULT_GROUP yaml /seed/infinite-system.yml

echo "[nacos-init] done."
