# infinite-admin-web

动物之森风格（[animal-island-ui](https://github.com/guakaigdg/animal-island-ui)）的 infinite 后台管理前端，**一套代码适配三端**：

| 端 | 方案 | 说明 |
| --- | --- | --- |
| **PC** | 响应式 Web（≥1024px 侧边栏布局） | 浏览器直接访问 |
| **App / 手机 H5** | 响应式移动布局（<1024px 底部标签栏 + 抽屉菜单） | 手机浏览器 / PWA 安装 / Capacitor 打包原生 App |
| **小程序** | web-view 壳加载同一套 H5 | 见 `miniprogram/` 目录，生产环境需配置业务域名 |

## 功能（对齐 infinite 后端接口）

- **认证**：账号密码登录（滑块验证码）、短信登录、注册、退出、Token 自动刷新（401 单飞刷新重试）
- **工作台**：小岛概况统计、快捷通道、角色 / 权限展示
- **系统管理**：用户（增删改查 / 状态 / 重置密码 / 分配角色）、角色（增删改查 / 分配菜单）、菜单（树形管理）、部门（树形管理）、岗位（增删改查）
- **权限**：按钮级权限标识（`system::user:create` 等）前端显隐控制，菜单按权限过滤
- **接口**：全部对接 infinite-gateway `/admin-api/system/**`（网关默认 `127.0.0.1:9000`）

## 技术栈

React 18 + TypeScript + Vite 5 + React Router 6 + animal-island-ui 1.8（零其它运行时依赖）

## 快速开始

```bash
pnpm install

# 开发（默认 Mock 模式，无需启动后端即可完整演示）
pnpm dev          # http://localhost:5173

# 开发（直连真实网关：先启动 nacos / infinite-gateway / infinite-system / infinite-infrabase）
pnpm dev:server   # VITE_ENABLE_MOCK=false，请求代理到 127.0.0.1:9000

`bash deploy/start-local.sh` 会启动本地后端和前端真实接口模式（`pnpm run dev:server`）。
首次初始化 MySQL 数据卷时会执行 `infinite-system/infinite-system-biz/src/main/resources/sql/rbac_init_data.sql`；
该脚本包含前端 Mock 的静态演示数据，演示账号密码统一为 `admin123`。已有 MySQL 数据卷不会自动重放初始化脚本。

> 交付边界：`deploy/` 只覆盖 PC/H5 这一套（混合模式 = 宿主机 vite dev server `:5173`；
> 全容器化 `docker compose --profile apps` = nginx 托管构建产物，入口 `http://127.0.0.1:8081/`）。
> 下面「三端适配」里的小程序壳工程与 Capacitor App 打包都不在部署范围内，见 [deploy/README.md](../deploy/README.md)。

# 构建
pnpm build
```

### Mock 模式演示账号

| 场景 | 账号 | 密码 | 说明 |
| --- | --- | --- | --- |
| 管理员 | `admin` | `admin123` | 全部权限 |
| 岛屿管理员 | `tanuki` | `tanuki123` | 部分权限（演示按钮级权限） |
| 短信登录 | `13800138000` | 验证码 `1234` | admin 的手机号 |

滑块验证码：拖动拼图块到缺口处（容差 ±6px），刷新按钮换一张。

### 对接真实后端

1. 启动 nacos 及 `infinite-gateway`（9000）、`infinite-system`、`infinite-infrabase`；Nacos 3.x 控制台地址为 `http://127.0.0.1:8088/`（8848 是 API 端口）
2. `pnpm dev:server`（或修改 `.env.development` 中 `VITE_GATEWAY_URL`）
3. 登录白名单已由网关 `security.ignore.white-url` 放行，无需额外配置

> 接口协议注意：`/system/menus/query/list` 与 `/system/posts/query/simple-list` 在后端直接返回裸 List（无 `BaseResponse` 包装），请求层 (`src/api/request.ts`) 已做兼容。

## 三端适配

### PC / 手机浏览器（同一构建产物）

`usePlatform()` 钩子按视口宽度（1024px 断点）自动切换布局：

- PC：左侧固定侧边栏 + 顶部标题栏
- 移动：顶部轻量栏 + 底部标签栏（工作台 / 用户 / 个人中心 / 更多）+ 右侧抽屉完整菜单
- `env(safe-area-inset-*)` 已适配 iPhone 刘海与底部横条

### App（Capacitor）

```bash
pnpm build
npm i -D @capacitor/cli && npm i @capacitor/core @capacitor/android
npx cap add android && npx cap sync && npx cap open android
```

`capacitor.config.ts` 已就绪（appId `io.adana.infinite.admin`）。也可直接以 PWA 安装（`manifest.webmanifest` 已内置）。

### 小程序（web-view）

`miniprogram/` 为微信小程序壳工程：

1. 微信开发者工具导入 `miniprogram/` 目录
2. 修改 `app.js` 中 `h5Url` 为你的 H5 地址（开发时勾选「不校验合法域名」加载内网 `http://IP:5173`）
3. 生产：H5 部署至 HTTPS 域名，在小程序管理后台配置业务域名后替换 `h5Url`

H5 端 `usePlatform()` 会识别小程序 web-view 环境（UA 含 `miniprogram`），可按需做差异化处理（如退出登录时通过 `wx.miniProgram.postMessage` 通知小程序壳）。

## 目录结构

```
infinite-admin-web/
├── mock/                  # 开发期 Mock 中间件（协议同构，含滑块验证码）
├── miniprogram/           # 微信小程序 web-view 壳
├── capacitor.config.ts    # App 打包配置
├── public/                # 静态资源（favicon / PWA manifest）
└── src/
    ├── api/               # 请求封装 + auth/captcha/system 接口
    ├── components/        # 滑块验证码 / 确认弹窗 / 状态标签
    ├── config/            # 导航与权限配置
    ├── hooks/             # usePlatform（三端检测）
    ├── layouts/           # 响应式主布局（PC / 移动）
    ├── pages/             # login / register / dashboard / profile / system/*
    ├── router/            # 路由与守卫（RequireAuth / GuestOnly）
    ├── store/             # AuthContext（会话 + 权限）
    ├── styles/            # 全局样式（全部使用 --animal-* 令牌）
    ├── types/             # 后端 DTO 类型定义
    └── utils/             # 格式化工具
```
