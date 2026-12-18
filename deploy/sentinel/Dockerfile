# Sentinel Dashboard：直接使用项目本地构建好的 jar，避免构建时联网下载
# 国内网络：BuildKit 不走 Kiri 的 registry-mirrors，基础镜像默认用加速前缀。
# 前缀提成 ARG，由 docker-compose.yml 的 sentinel.build.args 传入（与 deploy/.env 联动）：
# 置空即 docker.io 官方直连（library/eclipse-temurin 就是官方镜像的完整路径）
ARG REGISTRY_PREFIX=docker.m.daocloud.io/
FROM ${REGISTRY_PREFIX}library/eclipse-temurin:17-jre

ENV TZ=Asia/Shanghai
COPY sentinel-dashboard.jar /opt/sentinel-dashboard.jar

EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=5s --retries=20 --start-period=30s \
  CMD bash -c 'echo > /dev/tcp/127.0.0.1/8080' || exit 1
ENTRYPOINT ["java", "-Dserver.port=8080", "-jar", "/opt/sentinel-dashboard.jar"]
