# 业务应用运行镜像：gateway / system / infrabase 共用这一份，靠 ARG JAR 选要装哪个包。
# jar 不由本镜像构建，而是 deploy/apps/prepare-jars.sh 从各模块 target/ 拷进本目录（构建上下文）。
# 单独构建（正常走 compose，不必手工执行）：
#   bash deploy/apps/prepare-jars.sh
#   docker build --build-arg JAR=gateway.jar -t infinite/gateway:local deploy/apps
# 国内网络：BuildKit 不走 Kiri 的 registry-mirrors，基础镜像直接用加速前缀（同 deploy/sentinel/Dockerfile）；
# 前缀提成 ARG，换源/换官方源只需 --build-arg REGISTRY_PREFIX=
ARG REGISTRY_PREFIX=docker.m.daocloud.io/
FROM ${REGISTRY_PREFIX}library/eclipse-temurin:17-jre

# curl：compose 的 healthcheck 要访问 /actuator/health（temurin 镜像自带 bash 但没 curl）
# tzdata：确保 ENV TZ 真正生效（缺 tzdata 时设了 TZ 仍按 UTC 走，日志时间会差 8 小时）
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl tzdata \
    && rm -rf /var/lib/apt/lists/*

ENV TZ=Asia/Shanghai
# logback-spring.xml 的日志根目录（默认 ${user.home}/logs/csp），固定到镜像内已建好的可写目录
ENV LOG_PATH=/opt/app/logs

# 非 root 运行：用户名在 Kiri 里可能解析不了（见 deploy/Dockerfile 的同类注释），所以 USER 用数字 uid:gid
RUN useradd -r -u 10001 -d /opt/app -s /usr/sbin/nologin infinite \
    && mkdir -p /opt/app/logs \
    && chown -R 10001:10001 /opt/app

# JAR 由 compose 的 build.args 传入：gateway.jar / system.jar / infrabase.jar。
# 文件不存在时 COPY 会直接报错——先跑 deploy/apps/prepare-jars.sh。
ARG JAR=gateway.jar
COPY ${JAR} /opt/app/app.jar
RUN chown 10001:10001 /opt/app/app.jar

WORKDIR /opt/app

# 三个应用共用本文件，端口不同：gateway 9000 / system 9001 / infrabase 9999，Dubbo tri 20880/20881
EXPOSE 9000 9001 9999 20880 20881

# JAVA_TOOL_OPTIONS 由 compose 注入（地址开关、堆比例等，见 docker-compose.yml 的 x-app-environment）。
# JVM 本身也会读这个环境变量，这里显式展开是为了让 docker inspect 的命令行即最终生效参数；
# 重复的 -D/-XX 值相同，后出现的覆盖前者，无副作用。exec 让 java 成为 PID 1，docker stop 才拿得到 SIGTERM。
ENTRYPOINT ["sh", "-c", "exec java ${JAVA_TOOL_OPTIONS} -jar /opt/app/app.jar"]
