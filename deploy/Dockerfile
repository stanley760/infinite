# 一次性初始化镜像：等待 Nacos 就绪并创建项目 dev 命名空间
# 由 docker-compose.yml 中的 nacos-init 服务使用
# 国内网络：BuildKit 不走 Kiri 的 registry-mirrors，基础镜像默认用加速前缀。
# 前缀提成 ARG，由 docker-compose.yml 的 nacos-init.build.args 传入（与 deploy/.env 联动）：
# REGISTRY_PREFIX=docker.m.daocloud.io/ 走加速站，置空即 docker.io 官方直连
ARG REGISTRY_PREFIX=docker.m.daocloud.io/
FROM ${REGISTRY_PREFIX}curlimages/curl:8.11.1

USER root
COPY init-nacos.sh /init-nacos.sh
RUN chmod +x /init-nacos.sh
# 不切回 curl 用户：Kiri 在部分镜像中解析不了用户名，root 运行无副作用

# 显式用 /bin/sh 执行：即便脚本行尾被 git core.autocrlf 污染成 CRLF，
# 也只会报 "syntax error / bad interpreter" 这类可定位的错，而不是难查的 "not found"
ENTRYPOINT ["/bin/sh", "/init-nacos.sh"]
