# 本地部署说明（deploy/）

`deploy/` 是本仓库的本地开发部署：中间件用 Docker Compose 编排，业务应用**默认跑在宿主机**，
由 `start-local.sh` 构建并拉起。本文说明两种部署形态、脚本用法、端口清单，以及第 6 节那些
"修完仍然存在的边界"——改部署相关文件前请先扫一遍。

| 文件 | 作用 |
| --- | --- |
| `start-local.sh` / `start-local.bat` | 一键启动：起中间件 → 等就绪 → 构建 → 拉起宿主机应用（`.bat` 是 Windows 双击入口） |
| `stop-local.sh` / `stop-local.bat` | 停应用；`--down` 连中间件容器一起停 |
| `reset-local.sh` | `docker compose down -v`，清掉本项目全部本地数据卷后重建 |
| `docker-compose.yml` | 中间件 + 监控栈 + 全容器化应用（profile） |
| `init-nacos.sh` | 一次性容器 `nacos-init` 的入口：建 dev 命名空间、发布种子配置（见第 8 节） |
| `.env.example` | 复制成 `deploy/.env` 使用（`.env` 已 gitignore，含真实密钥） |
| `apps/prepare-jars.sh` | 全容器化模式的前置：把三个可运行 jar 拷进 `apps/` 构建上下文 |

## 1. 两种部署形态

| 形态 | 中间件 | 业务应用 | 前端 | 适用场景 |
| --- | --- | --- | --- | --- |
| **混合（默认）** | 容器 | 宿主机 JVM（`start-local.sh` 用 `nohup java -jar` 起） | 宿主机 vite dev server `:5173` | 日常开发：IDE 断点、改代码重启、不用重打镜像 |
| **全容器化（`apps` profile）** | 同上 | 容器 `gateway` / `system` / `infrabase` | nginx 托管 `dist`，`:8081` | 验证镜像交付、给同事演示、宿主机没装 JDK |

不带 `--profile apps` 时，`docker-compose.yml` 里的 `gateway/system/infrabase/web` 四个服务被整体忽略，
混合形态完全不受影响。

### 切到全容器化模式

```bash
mvn -DskipTests package                                       # 仓库根构建，产出三个可运行 jar
bash deploy/apps/prepare-jars.sh                              # 拷成 deploy/apps/{gateway,system,infrabase}.jar
docker compose -f deploy/docker-compose.yml --profile apps up -d --build
```

- jar 目标名与 `deploy/apps/Dockerfile` 的 `ARG JAR` 一一对应；`system/infrabase` 要用 spring-boot
  repackage 出来的 `-execute` 包（不带后缀那个是库 jar，`java -jar` 起不来），`prepare-jars.sh` 会校验并报错。
- `deploy/apps/*.jar` 每个 100~230MB，已在 `deploy/.gitignore` 里，不要提交。
- 前端镜像 `infinite-admin-web/Dockerfile` 是多阶段构建（node:20-alpine + pnpm → nginx:1.27-alpine），
  宿主机不需要先 `pnpm build`；反代配置是 `deploy/apps/nginx.conf`，运行时挂载，改它只要
  `docker compose ... restart web`，不必 rebuild。

三条必须知道的约束：

1. **端口互斥**：apps 服务会把宿主机 `9000/9001/9999` 绑走，与 `start-local.sh` 起的三个 JVM 是同一批端口，
   两种形态不能同时跑，切换前先 `bash deploy/stop-local.sh`。
2. **内存预算**：中间件全套约 4.5G（各服务 `mem_limit` 见 compose 注释），apps 再加 3G
   （`${APP_MEM_LIMIT:-1g}` × 3）。Docker VM 只有 ~8G 时，不要再同时开 `monitoring` profile。
3. **监控降级**：`business-apps` job 的目标是 `host.docker.internal:9000/9001/9999`（为宿主机模式设计），
   apps 模式下容器里的应用不保证被这个 job 抓到——看到目标 down、Apps Overview 缺图属已知限制，
   不是应用故障（详见 6.3）。

## 2. 前置条件

| 依赖 | 要求 | 自检 |
| --- | --- | --- |
| Docker | 带 compose v2（`docker compose version`），daemon 已启动 | `docker info` |
| JDK | 17（根 `pom.xml` 的 `java.version`） | `java -version` |
| Maven | `mvn` 在 PATH | `mvn -v` |
| Node + pnpm | 混合模式起 vite 用；`pnpm` 或 `corepack` 任一可用即可。新版 Node 已不再自带 corepack（本机实测 Node v26.1.0 只有 npm，两者都没有 → 脚本打 warn 并跳过 admin-web），需要显式 `npm i -g pnpm` | `pnpm -v` |
| bash | Windows 用 Git Bash；`start-local.bat` 内容就是 `bash "%~dp0start-local.sh" %*` | `bash --version` |

`start-local.sh` 开头会校验 `docker / java / mvn` 是否存在、`deploy/.env` 是否存在，缺任一直接报错退出，
不再"warn 一路到底、中间件没起来也照样构建并起 JVM"。

`pnpm` 与 `corepack` 都没有时脚本只打印 warn 并跳过 admin-web，后端不受影响；此时前端可自己
`cd infinite-admin-web && npx vite`。混合模式首次运行前建议先 `pnpm install`（脚本不负责装依赖）。

### INFINITE_ENCRYPT_PASSWORD（ENC 密文的解密密钥）

根 `pom.xml` 的 dev profile 把 5 个敏感值过滤成了 `ENC(...)` 密文（`nacos.server.username/password`、
`mysql.url/username/password`），运行期需要一个解密密钥。框架读取的优先级是：

1. JDK 安全属性：`$JAVA_HOME/conf/security/java.security` 里的 `infinite.encrypt.password`（优先级最高）；
2. 环境变量 `INFINITE_ENCRYPT_PASSWORD`；
3. JVM 参数 `-Dinfinite.encrypt.password=`。

部署侧已经把它收敛到 `deploy/.env` 一处：`start-local.sh` 会同时以环境变量和 `-D` 传给宿主机三个 JVM，
compose 的 `sentinel` 服务与 apps 三个应用容器也各自注入同一个变量（后者走 `x-app-environment` 锚点），
因此**新机器不再必须先改 JDK 配置**。
但注意第 1 项的优先级仍然最高——本机 JDK 里若配了另一个值，它会盖掉 `.env`，表现为"改了 .env 解密还是失败"。

这个值是**团队共享密钥**：通过安全渠道分发（口令库/内部文档），不随仓库提供；
`.env.example` 里故意留空，`deploy/.env` 已 gitignore。密钥与 pom 里的密文必须配对，
轮换密钥 = 重新加密这 5 个 `ENC(...)` 并重新构建 jar。

## 3. 快速开始

```bash
cp deploy/.env.example deploy/.env
# 至少填两项：
#   NACOS_AUTH_TOKEN        每台机器自己生成：openssl rand -base64 48
#                           （留空不行：镜像 startup 脚本会 exit 255，compose 用 ${VAR:?} 提前 fail-fast）
#   INFINITE_ENCRYPT_PASSWORD  团队分发值，见第 2 节末尾
bash deploy/start-local.sh
```

脚本按顺序做四件事：构建/复用 sentinel jar 并 `compose up -d --build` → 等关键端口就绪并校验 Nacos
命名空间 → `mvn -DskipTests package` → 后台拉起 gateway / system / infrabase / admin-web，
日志落在 `deploy/logs/*.log`（该目录已 gitignore）。

停止与重置：

| 目的 | 命令 |
| --- | --- |
| 只停应用、中间件容器保留 | `bash deploy/stop-local.sh` |
| 连中间件容器一起停（数据卷保留） | `bash deploy/stop-local.sh --down` |
| 只停指定应用 | `bash deploy/stop-local.sh --only gateway,system` |
| 清空全部本地数据（MySQL/Redis/Kafka/Nacos/监控） | `bash deploy/reset-local.sh`，交互输入 `yes`；`--yes` 供脚本调用。它会先跑 `stop-local.sh` 停掉宿主机应用，再 `down -v`（只删本项目的十个命名卷，不碰镜像与 bind mount 配置） |

常用开关（命令行环境变量或写进 `deploy/.env`，两者等效）：

| 变量 | 默认 | 作用 |
| --- | --- | --- |
| `START_WEB` | `true` | `false` 跳过 admin-web 的 vite dev server |
| `START_MONITORING` | `true` | `false`（或 `--no-monitoring`）不起监控栈 |
| `APP_XMX` | `1g` | 宿主机三个应用 JVM 的 `-Xmx` |
| `APP_MEM_LIMIT` | `1g` | apps 模式每个应用容器的 `mem_limit` |
| `FORCE_SENTINEL_BUILD` | `false` | `true` 强制重打 fork 版 Sentinel Dashboard jar |

`start-local.sh` 是幂等的：pid 文件里的进程还活着、或目标端口已被监听，就跳过该应用并提示先执行
`stop-local.sh`，不会起第二个实例、也不会覆盖 pid 留下孤儿进程。脚本前台结束时（`Ctrl+C`）只停本次
拉起的应用，中间件容器保留（`restart: unless-stopped`）。

## 4. 端口清单

**所有 compose 端口都只绑定 `127.0.0.1`**，不会暴露到局域网；跨容器互访走 compose 内部网络，不受该绑定影响。

### 中间件（始终启动）

| 端口 | 服务 | 宿主机用途 |
| --- | --- | --- |
| `3306` | MySQL 8.0 | 应用数据源、客户端连库 |
| `6379` | Redis 7 | 缓存 |
| `9092` | Kafka 3.9（KRaft） | 消息；容器内另有 `kafka:9094` INTERNAL listener |
| `8848` | Nacos API | 注册中心 + 配置中心（gRPC `9848` / `9849` 也发布了） |
| `8088` | Nacos 3.x 控制台 | 浏览器入口；容器内是 8080，**宿主机 8080 留给 Sentinel** |
| `2379` | etcd 3.5 | 雪花 ID 协调器（容器内另有 `2378` 指标端口，未发布） |
| `8080` | Sentinel Dashboard | 限流/降级控制台 |

### 监控栈（`monitoring` profile，`start-local.sh` 默认启用）

| 端口 | 服务 |
| --- | --- |
| `9090` | Prometheus |
| `9093` | Alertmanager |
| `3000` | Grafana |
| `3200` | Tempo（HTTP API / Grafana 数据源） |
| `4317` / `4318` / `13133` | OTel Collector（OTLP gRPC / OTLP HTTP / health_check） |
| `9100` / `9104` / `9121` / `9308` | node / mysqld / redis / kafka exporter |

### 业务应用

| 端口 | 混合模式（宿主机进程） | apps 模式（容器） |
| --- | --- | --- |
| `9000` | infinite-gateway | infinite-gateway |
| `9001` | infinite-system-biz | infinite-system-biz |
| `9999` | infinite-infrabase-biz | infinite-infrabase-biz |
| `5173` | admin-web（vite dev server） | — |
| `8081` | — | admin-web（nginx 托管 dist） |
| Dubbo tri | `system` 20880、`infrabase` 20881（`start-local.sh` 用 `-Ddubbo.protocol.port=20881` 与 system 错开），宿主进程监听，不经 compose 发布 | 各自容器内监听，`infrabase` 由 `DUBBO_PROTOCOL_PORT=20881` 指定 |

## 5. 监控与可观测入口

| 入口 | 地址 | 说明 |
| --- | --- | --- |
| Grafana | <http://127.0.0.1:3000> | 账号 `admin` / `.env` 的 `GRAFANA_ADMIN_PASSWORD`；面板在 folder `Infinite` |
| Prometheus | <http://127.0.0.1:9090> | 配了 `--web.enable-lifecycle`，仅回环可达 |
| Alertmanager | <http://127.0.0.1:9093> | 告警在这里看（见 6.3 的 webhook 边界） |
| Tempo | <http://127.0.0.1:3200> | 一般不直接开，走 Grafana Explore → Tempo |
| Sentinel | <http://127.0.0.1:8080> | 规则来源是 Nacos 的 `SENTINEL_GROUP` |
| Nacos 控制台 | <http://127.0.0.1:8088/> | 命名空间 `dev`（ID 见 `.env` 的 `NACOS_NAMESPACE_ID`） |

Grafana 预置了三个面板（`monitoring/grafana/dashboards/`，以 file provider 加载，`disableDeletion`）：

- **Infinite / Apps Overview**：`Up`、HTTP 5xx 率、JVM 堆。依赖 `business-apps` job 抓宿主机的应用。
- **Infinite / Middleware**：抓取状态、MySQL/Redis/Kafka 采集与容量、Node CPU/内存/磁盘。
- **Infinite / Sentinel**：Pass / Block / Exception QPS、平均 RT。

线程池（`dtp_*`）面板与告警规则已被移除——本部署没有任何线程池被 DynamicTp 纳管，指标永不产生，
留着只会误导排障；恢复条件写在 `monitoring/prometheus/rules/apps.yml` 的注释里。

## 6. 已知坑与约定（修复后仍然存在的边界）

### 6.1 数据与状态

- **`/docker-entrypoint-initdb.d` 只在空数据卷执行**。改了 `rbac_tables.sql` / `rbac_init_data.sql` /
  `sys_tables.sql` / `infra_script.sql`，老卷不会补表——要么 `bash deploy/reset-local.sh`，
  要么把 DDL 放进 `src/main/resources/db/schema/`（应用启动时由 `infinite.mybatis.sql.schema-locations`
  幂等执行，脚本必须全部 `CREATE TABLE IF NOT EXISTS` 写法，现有三个范例：`leaf_segment.sql`、
  `oauth2_jwt_key.sql`、`cache_tables.sql`）。
- **改 `.env` 的 `MYSQL_ROOT_PASSWORD` 对已有卷无效**。卷里的口令是首次 initdb 时建立的，之后 compose
  只是把它当环境变量塞进去，healthcheck 却用新口令连旧库 → mysql 永久 unhealthy，而 `3306` 照常监听、
  `start-local.sh` 的端口等待也过，表现是"没报错但坏了"。`REDIS_PASSWORD`、`NACOS_NAMESPACE_ID` 同理。
  统一的处理办法就是 `reset-local.sh`。
- **MySQL 库名事实上固定为 `infinite`**。SQL 脚本已去掉硬编码 `USE infinite;`（改由 initdb 在
  `MYSQL_DATABASE` 下执行），但实体是 `@Table(schema = "infinite")`，改 `.env` 的 `MYSQL_DATABASE`
  只会让应用连不上——别改名。
- **Nacos 的数据在 `nacos-data` 卷**（内嵌 Derby 与命名/配置数据都在 `/home/nacos/data`）。
  卷被删就等于命名空间和全部种子配置没了，只有重新跑 `nacos-init` 才能恢复。

### 6.2 Nacos

- **`nacos-init` 只在完整的 `docker compose up -d` 里重跑**。`nacos-data` 卷还在，重建容器不会丢配置；
  但一次性容器不会被定向重建带起来（`up -d nacos`、`--force-recreate nacos` 都不会——`sentinel` 依赖的
  `service_completed_successfully` 会被上一次的退出码满足）。于是有两处静默坑：卷被清过之后
  Nacos 是空的而整套看起来 healthy；改了种子文件想重发则会被"已存在不覆盖"挡掉（见第 8 节）。
  **改 nacos 段配置或升级 nacos 镜像后，请执行完整的 `up -d`**，
  或 `docker compose -f deploy/docker-compose.yml up -d --force-recreate nacos nacos-init`。
- **命名空间 ID 有两个必须一致的来源**：`.env` 的 `NACOS_NAMESPACE_ID`（compose 与 `init-nacos.sh` 都读它，
  建空间、发配置用它），以及根 `pom.xml` dev profile 的 `nacos.namespace`（被 `@nacos.namespace@` 过滤进 jar，
  应用订阅用它）。两边不一致时应用走 `optional:nacos:` 静默降级——读不到配置也不报错。
  `start-local.sh` 起栈后会查一次命名空间列表并在缺失时告警，但它只能提示，不能替你改 pom。
- **infrabase 没有应用级种子**（不存在 `infinite-infrabase.yml`），它的配置全部来自 jar 内
  `application-dev.yml` 加共享的 `infinite-common.yml` / `infinite-microservice.yml`。要给它加远程配置，
  得同时补 compose 挂载和 `init-nacos.sh` 的 `publish_config`。
- **种子按原样发布，中文注释保留**：`init-nacos.sh` 发布前只做一次 UTF-8 结构校验（`is_utf8`，非法时打
  warn 但不改写内容），不再像早期版本那样用 `tr -d '\200-\377'` 把所有非 ASCII 字节剥掉——那会把仓库里
  合法的 UTF-8 中文一起毁掉（实测 `infinite-system.yml` 少了 47 个汉字），配置值里写中文还会被静默截断。
  实测 Nacos 的 v1 接口对 UTF-8 内容是字节级原样存取（含中文的 52 字节发进去、取回来逐字节相同）。
  注意校验只在容器里 `od`/`awk` 都可用时才生效（curl 镜像缺工具时直接跳过，不会阻断发布）。
- **应用 JVM 必须按 UTF-8 跑**（部署侧已代为处理）。spring-cloud-alibaba 的 `NacosDataParserHandler`
  与框架的 `CustomerNacosPropertySourceBuilder` 都用平台默认字符集把 Nacos 下发的内容转字节，
  再交给 SnakeYAML 严格按 UTF-8 解码；本机 JDK 17 + zh-CN Windows 实测 `file.encoding=GBK`，
  含中文的种子配置会抛 `MalformedInputException`，**那份配置的属性被整份丢弃**
  （实测后果：`infinite-gateway.yml` 的路由全丢、`infinite-microservice.yml` 的缓存配置全丢，
  表现为 `no remote cache builder: default` 起不来）。
  因此 `start-local.sh` 给三个 JVM 加了 `-Dfile.encoding=UTF-8`，compose 的 `x-app-environment`
  也给 apps 容器加了同名参数（`eclipse-temurin` 镜像没有 locale，JDK 17 的默认字符集同样不是 UTF-8）。
  自己用 IDE 起应用时请把 `-Dfile.encoding=UTF-8` 加进 VM options，否则会复现上面这套故障。

### 6.3 监控

- **告警默认不会真的通知任何人**。`alertmanager.yml` 的 webhook 由 `.env` 的 `ALERT_WEBHOOK_URL` 渲染，
  默认值 `http://host.docker.internal:18080/alert` 是占位地址，仓库里没有任何监听者，告警只在
  Alertmanager UI（`:9093`）可见。接真实渠道（企业微信/钉钉机器人或自建接收端）时改这个变量即可，
  投递失败会被 `AlertmanagerNotificationFailing` 规则自己告出来。
- **apps 模式的容器应用不在 `business-apps` job 的抓取范围内**（该 job 指向 `host.docker.internal`，
  为宿主机模式设计）。这里没有另加指向容器服务名的 job，因为 apps profile 未启用时那些目标会恒 down，
  反而触发 `AppDown` 误报。
- **Sentinel 面板目前没有数据**：`sentinel_*`（pass/block/exception QPS、avg RT）序列在本部署里为 0 条，
  所以 `Infinite / Sentinel` 面板与 `SentinelBlockSurge` 规则都是空的。
  实测链路只走通了一半：三个应用的心跳确实打到了 dashboard（`/registry/machine` 在 2026-12-18 的记录里
  有 35 次），command center 也在宿主机监听了 8719/8720，但 dashboard 从未回连拉取应用的 metric log
  ——容器内 `/root/logs/csp/sentinel-dashboard-metrics.log` 只有 dashboard 自身的 `__total_inbound_traffic__`，
  `sentinel-record.log` 里也没有任何回连错误。`up{job="sentinel-dashboard"}` 与 `SentinelDashboardDown`
  规则不受影响（抓的是容器自身的 actuator）。定位方向：dashboard 按心跳里上报的 IP 回连宿主机 8719，
  而心跳来源 IP 在容器网络里是 host-gateway，回连目标与实际可达地址可能对不上。
- **node-exporter 报的是 Docker VM 的指标**，不是 Windows 宿主本身（容器里只能看到 WSL2/Kiri 那台 Linux VM）。
  这台 VM 正是 mysql/redis/kafka/nacos 的真实宿主，所以"中间件宿主有没有被压满"依然可读；
  要看 Windows 宿主得另装 wmi-exporter。
- **etcd / nacos / otel-collector 的指标只在容器网内抓**（`2378`、`/nacos/actuator/prometheus`、`8888`
  都没有发布到宿主机），属正常设计。

### 6.4 运行边界

- **每个服务都有 `mem_limit`**（取值依据写在 compose 顶部注释），宿主机应用有 `-Xmx${APP_XMX:-1g}`。
  上限是按本机 ~8G 的 Docker VM 定的，机器更小就把 `APP_MEM_LIMIT` / `APP_XMX` 调低，
  或者不要同时开 `monitoring` 与 `apps`。
- **容器日志已轮转**（json-file 10MB × 3 份，`x-logging` 锚点）；**宿主机日志只有粗粒度处理**：
  `start-local.sh` 启动前把 `deploy/logs/*.log` 里超过 50MB 的文件截断，运行期间不再轮转，
  长期挂机排障时仍需自己留意磁盘。
- **nacos 容器 `date` 显示 UTC 属预期**：该镜像不带 tzdata，设了 `TZ` 也只对 JVM 生效（JVM 自带 tzdb，
  所以 nacos 应用日志是 +08），差的只是容器内 shell/工具的时间。
- **时区统一走 `TZ`**（`x-tz` 锚点，全部服务共用，默认 `Asia/Shanghai`）；改成 `UTC` 也是 `.env` 一处。
- **改了 framework 模块后必须 `mvn clean package`**，`mvn -DskipTests package` 不保证刷新应用的可执行 fat jar。
  实测（本仓库的 `maven-jar-plugin` 是 2.4，`forceCreation` 默认 false）：改完
  `infinite-spring-boot-starter-registercenter` 后跑不带 clean 的 `package`，
  模块自己的 jar 更新了，`infinite-gateway.jar` 里嵌的却还是上一轮那份旧 starter class
  （用 `unzip -p infinite-gateway.jar BOOT-INF/lib/...registercenter*.jar` 反编译对比确认），
  表现为"代码改了但行为没变"。改 framework/公共模块后请：
  `mvn -DskipTests clean package`，或至少删掉三个应用的 fat jar 再 package。

### 6.5 镜像源

- **`REGISTRY_PREFIX` 默认是 `docker.m.daocloud.io/`**（国内直连 Docker Hub 基本拉不动）。
  compose 用的是 `${REGISTRY_PREFIX-...}`（无冒号），所以 `.env` 里 **留空 `REGISTRY_PREFIX=` 就是官方直连**，
  此时官方镜像写作 `library/mysql:8.0` 这种完整路径，能不能拉到取决于机器可否直连 `registry-1.docker.io`。
  换自建 harbor 就填它的前缀。`deploy/Dockerfile`（nacos-init）与 `deploy/sentinel/Dockerfile` 的 `FROM`
  由 compose 的 `build.args` 自动接同一个值；`deploy/apps/Dockerfile` 与 `infinite-admin-web/Dockerfile`
  没有接（各有同名 `ARG` 默认值），要换源得手工 `docker build --build-arg REGISTRY_PREFIX=`。
- **`etcd` 是例外**：它来自 quay.io，而 `docker.m.daocloud.io` 只代理 docker.io，拼进去会被拒。
  所以 etcd 单独用 `ETCD_REGISTRY_PREFIX`，默认保持 `quay.io/` 直连；quay 系要加速时设
  `ETCD_REGISTRY_PREFIX=quay.m.daocloud.io/`。
- **首次在新机器上直接 `docker compose up -d` 可能失败**：`sentinel` 服务的镜像要 COPY
  `deploy/sentinel/sentinel-dashboard.jar`，而这个 jar 被 gitignore（由 `start-local.sh` 构建并拷入）。
  本机已有 `infinite/sentinel-dashboard:local` 镜像时能侥幸复用，干净机器上会走构建并报错。
  新机器请一律先 `bash deploy/start-local.sh`。

### 6.6 交付边界

`deploy/` 只负责：**中间件容器 + 监控栈 + 三个后端应用（gateway / system / infrabase，宿主机或 apps 容器）
+ Sentinel Dashboard + PC/H5 前端**（混合模式的 vite dev server，apps 模式的 nginx 托管）。

- **微信小程序不在部署范围内**：`infinite-admin-web/miniprogram/` 是 web-view 壳工程，
  用微信开发者工具单独导入该目录、把 `app.js` 的 `h5Url` 指到你的 H5 地址，与 compose 无关。
- **Capacitor App 打包也不在范围内**：`capacitor.config.ts` 只是配置，仓库里没有装 `@capacitor/*`
  依赖，需要自行 `npm i -D @capacitor/cli && npm i @capacitor/core @capacitor/android` 再
  `npx cap add android && npx cap sync`。

## 7. 目录结构

```
deploy/
├── docker-compose.yml          # 中间件 + monitoring profile + apps profile
├── .env / .env.example         # 口令与开关（.env 不入库，只提交模板）
├── start-local.sh|.bat         # 一键启动（构建 + 起栈 + 渲染监控配置 + 起应用）
├── stop-local.sh|.bat          # 停应用，--down 连容器
├── reset-local.sh              # down -v 清全部命名卷（交互确认）
├── init-nacos.sh               # nacos-init 入口：建命名空间 + 发布种子配置
├── Dockerfile                  # nacos-init 镜像（curlimages/curl）
├── sentinel/                   # Sentinel Dashboard 镜像 + 构建期需要的 jar（gitignore）
├── README.md                   # 本文
├── nacos/application.properties # 开 v1/v2 兼容、暴露 prometheus 端点；鉴权以 compose 的 NACOS_AUTH_* 为准
├── apps/                       # 全容器化模式：应用 Dockerfile / prepare-jars.sh / nginx.conf
├── monitoring/
│   ├── prometheus/{prometheus.yml,rules/apps.yml}
│   ├── alertmanager/alertmanager.yml.tpl      # 渲染产物 alertmanager.yml 不入库
│   ├── mysqld-exporter/my.cnf.tpl             # 渲染产物 my.cnf 不入库
│   ├── grafana/{provisioning,dashboards}
│   ├── otel/collector-config.yml
│   └── tempo/tempo.yml
├── otel/                       # opentelemetry-javaagent.jar（下载而来，gitignore）
└── logs/                       # 宿主机应用日志与 pid 文件（gitignore）
```

数据持久化：`mysql-data / redis-data / kafka-data / nacos-data / nacos-logs / etcd-data /
prometheus-data / alertmanager-data / grafana-data / tempo-data` 十个命名卷，
`reset-local.sh` 会全部删除，其余文件（bind mount 的配置）不受影响。

## 8. 种子配置发布机制

`nacos-init`（`init-nacos.sh`）等 Nacos 就绪后：探测 v3 admin API（3.x）还是 v1 console（2.x）→
建 `dev` 命名空间 → 逐个发布种子。

| dataId | group | 源文件（compose 挂载进 `/seed`） |
| --- | --- | --- |
| `infinite-common.yml` | DEFAULT_GROUP | `infinite-framework/infinite-spring-boot-starter-web/src/main/resources/infinite-common.yml` |
| `infinite-microservice.yml` | DEFAULT_GROUP | 同目录的 `infinite-microservice.yml`（发布前把 `192.168.215.2` 改成 `127.0.0.1`，并追加 `id.coordinator.type: etcd`、`kafka.enabled: true`） |
| `infinite-gateway-gw-flow-rules` | SENTINEL_GROUP | `infinite-gateway/src/main/resources/sentinel/sentinel-gw-flow-rules.json` |
| `infinite-gateway-gw-api-rules` | SENTINEL_GROUP | `infinite-gateway/src/main/resources/sentinel/sentinel-gw-api-rules.json` |
| `infinite-system-degrade-rules` | SENTINEL_GROUP | `infinite-system/infinite-system-biz/src/main/resources/sentinel/infinite-system-degrade-rules.json` |
| `infinite-gateway.yml` | DEFAULT_GROUP | `infinite-gateway/src/main/resources/infinite-gateway.yml` |
| `infinite-system.yml` | DEFAULT_GROUP | `infinite-system/infinite-system-biz/src/main/resources/infinite-system.yml` |

约定：

- **幂等，已存在不覆盖**——脚本判到 dataId 已存在就只打印 `already exists, skip`，
  你在 Nacos 控制台改过的值不会被下一次启动冲掉。反过来也成立：**改了仓库里的种子文件，
  重跑 `up -d` 并不会把新内容发布上去**。想让改动生效，先到控制台删掉那条配置再跑完整
  `docker compose -f deploy/docker-compose.yml up -d`（或 `reset-local.sh` 连卷一起清掉重建）。
- 存在性判断与发布都走 v1 config API（`/nacos/v1/cs/configs`），依赖
  `nacos/application.properties` 末尾开启的 v1/v2 兼容开关；该接口在 3.x 上对"不存在"返回 404，
  脚本刻意用响应体文本 `config data not exist` 判断而不是 `-f`，别顺手加 `-f` 把脚本改坏。
- **dataId 不带 `.json` 后缀**，且必须与客户端订阅约定一致：网关订 `${app}-gw-flow-rules` / `-gw-api-rules`，
  RPC starter 订 `${app}-flow-rules` / `${app}-degrade-rules`。
- **故意不发布 `infinite-system-flow-rules`**：仓库里没有真实的 system 限流种子。
  此前这一行误用降级规则文件充当 flow-rules（降级 JSON 被按 `FlowRule` 解析就成了 `count=0.5` 的限流）。
  宁缺毋错——将来有真种子时补文件 + 补挂载 + 补一行 `publish_config`。
- 种子文件缺失会打 `[warn] seed file ... not found` 并跳过该 dataId（不静默），
  看到该警告说明 compose 的挂载路径需要修。
