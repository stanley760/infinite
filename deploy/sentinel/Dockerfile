# Sentinel Dashboard：直接使用项目本地构建好的 jar，避免构建时联网下载
# 国内网络：BuildKit 不走 Kiri 的 registry-mirrors，基础镜像直接用加速前缀
FROM docker.m.daocloud.io/library/eclipse-temurin:17-jre

ENV TZ=Asia/Shanghai
COPY sentinel-dashboard.jar /opt/sentinel-dashboard.jar

EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=5s --retries=20 --start-period=30s \
  CMD bash -c 'echo > /dev/tcp/127.0.0.1/8080' || exit 1
ENTRYPOINT ["java", "-Dserver.port=8080", "-jar", "/opt/sentinel-dashboard.jar"]
