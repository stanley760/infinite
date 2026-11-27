# 注意：本文件不是官方 Sentinel Dashboard 的 Dockerfile。
# 本项目使用的是 fork（Spring Boot 4 / Java 17 / Vue3 / Sentinel 1.8.8），
# 切勿下载官方 1.8.9 jar 或在 Java 8 上运行 —— 那样会丢失 Nacos 规则持久化等定制功能。
#
# 正确部署方式见 deploy/sentinel/Dockerfile：宿主机 mvn package 后，
# 把 target/sentinel-dashboard.jar 拷入运行时镜像。Compose 使用的也是那一份。
#
# 若需在本模块目录直接构建（要求 target/ 下已有 jar）：
#   mvn -q -DskipTests -f ../pom.xml package
#   docker build -t infinite/sentinel-dashboard:local -f Dockerfile .
FROM docker.m.daocloud.io/library/eclipse-temurin:17-jre

ENV TZ=Asia/Shanghai
COPY target/sentinel-dashboard.jar /opt/sentinel-dashboard.jar
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=5s --retries=20 --start-period=30s \
  CMD bash -c 'echo > /dev/tcp/127.0.0.1/8080' || exit 1
ENTRYPOINT ["java", "-Dserver.port=8080", "-jar", "/opt/sentinel-dashboard.jar"]
