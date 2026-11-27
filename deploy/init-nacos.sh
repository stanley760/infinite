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

# 首次启动把项目内模板发布到 Nacos，避免应用因缺少共享配置而启动失败。
# 已存在则不覆盖，保留使用者在 Nacos 控制台的修改。
publish_config() {
  data_id="$1"
  group="$2"
  type="$3"
  file="$4"
  [ -f "$file" ] || return 0
  # 不存在的配置返回 "config data not exist"（v1/cs/configs 在 3.x 兼容模式下仍可用）
  if curl -s "$NACOS_ADDR/nacos/v1/cs/configs?dataId=$data_id&group=$group&tenant=$NAMESPACE_ID" 2>/dev/null | grep -q 'config data not exist'; then
    echo "[nacos-init] publishing $data_id (group=$group)"
    # 项目内 Nacos 客户端用 data.getBytes()（平台默认编码）再交给 SnakeYAML，
    # 中文注释在 GBK 环境下会变成非法 UTF-8；发布时剥离非 ASCII 字节规避。
    tr -d '\200-\377' < "$file" > /tmp/nacos-seed-content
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
publish_config infinite-system-flow-rules SENTINEL_GROUP json /seed/infinite-system-degrade-rules.json
# 应用级配置（dev profile 通过 optional:nacos:${spring.application.name}.yml 导入，含网关路由）
publish_config infinite-gateway.yml DEFAULT_GROUP yaml /seed/infinite-gateway.yml
publish_config infinite-system.yml DEFAULT_GROUP yaml /seed/infinite-system.yml

echo "[nacos-init] done."
