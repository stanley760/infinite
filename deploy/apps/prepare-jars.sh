#!/usr/bin/env bash
# 全容器化模式（docker compose --profile apps）的构建前置：
# 把 mvn 产出的三个可运行 jar 拷进本目录（= compose 里 apps 服务的构建上下文），
# 目标文件名 gateway.jar / system.jar / infrabase.jar 与 Dockerfile 的 ARG JAR 一一对应。
#
# 为什么不在镜像里跑 mvn 构建：本部署是本地开发用，BuildKit 里既没有 Maven 仓库缓存也连不通
# 内网依赖，构建期联网拉依赖会让每次 up -d --build 都变成分钟级；沿用 deploy/sentinel/Dockerfile
# 的做法——直接用宿主机已构建好的 jar。
#
# 用法：
#   mvn -DskipTests package                      # 仓库根构建（deploy/start-local.sh 也是这一步）
#   bash deploy/apps/prepare-jars.sh             # 拷 jar
#   docker compose -f deploy/docker-compose.yml --profile apps up -d --build
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/../.." && pwd)"

# 可运行 jar 路径（与 deploy/start-local.sh 的 run_app 调用保持一致）：
# gateway 的 boot jar 就是 infinite-gateway.jar；system/infrabase 加了 repackage classifier=execute，
# 可运行包带 -execute 后缀，去掉后缀的那个是普通库 jar（没有 Main-Class，java -jar 起不来），不能拷错。
declare -a MISSING=()

copy_jar() {
  local src="$1" dst="$2"
  if [ ! -f "$src" ]; then
    MISSING+=("${src#"$ROOT_DIR"/}")
    return 1
  fi
  cp -f "$src" "$SCRIPT_DIR/$dst"
  echo "[ok] ${src#"$ROOT_DIR"/} -> deploy/apps/$dst ($(du -h "$SCRIPT_DIR/$dst" | cut -f1 | tr -d ' '))"
}

copy_jar "$ROOT_DIR/infinite-gateway/target/infinite-gateway.jar" gateway.jar || true
copy_jar "$ROOT_DIR/infinite-system/infinite-system-biz/target/infinite-system-biz-execute.jar" system.jar || true
copy_jar "$ROOT_DIR/infinite-infrabase/infinite-infrabase-biz/target/infinite-infrabase-biz-execute.jar" infrabase.jar || true

if [ ${#MISSING[@]} -gt 0 ]; then
  echo "[error] 以下 jar 不存在，无法作为镜像构建上下文：" >&2
  for m in "${MISSING[@]}"; do
    echo "        - $m" >&2
  done
  echo "        请在仓库根先执行 mvn -DskipTests package（只跑单个模块可用 mvn -DskipTests -pl <模块> -am package）" >&2
  echo "        注意 system/infrabase 需要 spring-boot repackage 的 -execute 包，只 install 不 package 是拿不到的" >&2
  exit 1
fi

echo "jar 已就绪，可执行：docker compose -f deploy/docker-compose.yml --profile apps up -d --build"
