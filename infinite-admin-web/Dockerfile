# infinite-admin-web：多阶段构建，node 侧出 dist，nginx 侧只做静态托管（镜像里不含 node_modules）
#
# 构建上下文必须是本目录（compose 里写的是 context: ../infinite-admin-web），
# 排除规则见同目录 .dockerignore；nginx 反代配置不在这里 COPY——它在 deploy/apps/nginx.conf，
# 由 compose 在运行时挂载（构建上下文跨不到 deploy/，挂载方式与监控栈各服务一致）。
#
# 国内网络：BuildKit 不走 Kiri 的 registry-mirrors，基础镜像与依赖下载源都用加速地址；
# 与后端镜像同理，前缀提成 ARG。
ARG REGISTRY_PREFIX=docker.m.daocloud.io/

# -------------------- 阶段 1：构建 --------------------
FROM ${REGISTRY_PREFIX}library/node:20-alpine AS build
WORKDIR /build

# lockfile 由 pnpm 12 生成（node_modules/.modules.yaml 记录的是 pnpm@12.23.0），
# 版本必须与锁文件匹配，否则 --frozen-lockfile 会直接判锁文件过期。
#
# 用 npm 全局装 pnpm，不用 corepack prepare：corepack 要访问 registry 的
# /pnpm/<version> 元数据端点，实测失败（Internal Error: Error when performing the request
# to https://registry.npmmirror.com/pnpm/12.23.0），npm 只按 --registry 取 tarball，稳定可用。
#
# NPM_REGISTRY 提成 ARG：默认 npmmirror（国内快），海外机器可
#   docker build --build-arg NPM_REGISTRY=https://registry.npmjs.org ...
# pnpm 12 实测不读 npm_config_registry 环境变量（曾仍然去 registry.npmjs.org 取包），
# 所以写一份 ~/.npmrc 并在 install 时再显式 --registry。
#
# --network=host 是必需的，不是加速手段：实测容器默认 bridge 网络出去时
# registry.npmmirror.com 直接 ETIMEDOUT（同一容器里 registry.npmjs.org 通），
# 而 --network host 下两者都通 —— 这是 Kiri/Docker Desktop 的 NAT 对该域名的行为，
# 不加就会卡在 npm/pnpm 的第一步。若你的环境 bridge 网络能直连所选 registry，可去掉它。
ARG NPM_REGISTRY=https://registry.npmmirror.com
ARG PNPM_VERSION=12.23.0
ENV npm_config_registry=${NPM_REGISTRY}
RUN --network=host npm install -g --registry "$NPM_REGISTRY" pnpm@${PNPM_VERSION} \
    && printf 'registry=%s\n' "$NPM_REGISTRY" > "$HOME/.npmrc" \
    && pnpm --version

# 先只拷依赖清单：改业务源码不会让 pnpm install 这一层缓存失效
COPY package.json pnpm-lock.yaml pnpm-workspace.yaml ./
# --registry 再显式给一次：万一上面 .npmrc 的路径/权限有变，也不会退回 npmjs 直连
RUN --network=host pnpm install --frozen-lockfile --registry "$NPM_REGISTRY"

COPY . .

# 等价于 package.json 的 build = `tsc -b && vite build`，拆成两步是因为要把 --base=/ 只传给 vite：
# pnpm 会把无法识别的选项当成自己的参数报错，`pnpm build --base=/` 不可靠。
# 第一步的类型检查失败就让镜像构建报错，不绕过（本地 `tsc -b --force` 当前是通过的）。
# VITE_ENABLE_MOCK=false 与 dev:server 一致（托管形态必须打真接口，不能带 dev 期的 mock 中间件）。
# --base=/ 覆盖 vite.config.ts 写死的 base:'./'：前端用 BrowserRouter，相对路径会让
# /system/user 这类深链接刷新时去 /system/assets/*.js 取资源（又被 try_files 回退成 index.html）→ 白屏；
# 本镜像固定挂在站点根路径，所以用绝对资源路径。
RUN VITE_ENABLE_MOCK=false pnpm exec tsc -b \
    && VITE_ENABLE_MOCK=false pnpm exec vite build --base=/

# -------------------- 阶段 2：托管 --------------------
FROM ${REGISTRY_PREFIX}library/nginx:1.27-alpine
ENV TZ=Asia/Shanghai

# 删掉自带站点：compose 会把 deploy/apps/nginx.conf 挂到 /etc/nginx/conf.d/infinite-admin.conf，
# 留着 default.conf 会与它抢 80 端口的 server 匹配（Host: localhost 会命中欢迎页）。
RUN rm -f /etc/nginx/conf.d/default.conf

COPY --from=build /build/dist /usr/share/nginx/html
EXPOSE 80
