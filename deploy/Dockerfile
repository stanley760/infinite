# 一次性初始化镜像：等待 Nacos 就绪并创建项目 dev 命名空间
# 由 docker-compose.yml 中的 nacos-init 服务使用
# 国内网络：BuildKit 不走 Kiri 的 registry-mirrors，基础镜像直接用加速前缀
FROM docker.m.daocloud.io/curlimages/curl:8.11.1

USER root
COPY init-nacos.sh /init-nacos.sh
RUN chmod +x /init-nacos.sh
# 不切回 curl 用户：Kiri 在部分镜像中解析不了用户名，root 运行无副作用

ENTRYPOINT ["/init-nacos.sh"]
