# 灰度发布操作手册（Runbook）

> 适用对象：负责 infinite 微服务灰度发布与回滚的开发/运维人员。
> 前置阅读：[README 第 9 节 - 灰度发布](../README.md#9-灰度发布)（规则格式、决策优先级、全链路机制）。
>
> 核心事实：**所有灰度规则变更都通过 Nacos 发布**（Data ID `infinite-gateway-gray-rules`，Group `DEFAULT_GROUP`），网关监听热更新、秒级生效、**无需重启**；网关不提供规则写接口（`GET /gateway/gray/rules` 仅只读查询）。

下文以 `infinite-system` 为示例服务、网关地址 `http://localhost:9000`、灰度版本 `v2`、正式版本 `v1` 为例。

## 1. 发布前检查

逐项确认，全部通过后才开始切流：

- [ ] **灰度实例已注册**：Nacos 控制台服务列表中 `infinite-system` 出现新实例，且实例元数据 `metadata.version = v2`（网关版本筛选依据）
- [ ] **Dubbo 灰度标记**：灰度实例已配置 `dubbo.provider.parameters.gray-version: v2`，且与 Nacos `metadata.version` **同值**（可通过 Dubbo QoS、启动日志或配置文件确认）
- [ ] **消费端灰度 LB**：需要全链路灰度的服务已显式配置 `dubbo.consumer.loadbalance: infiniteGray`（**不默认开启**，漏配则 Dubbo 调用不走灰度）
- [ ] **链路 starter 已升级**：调用链上所有服务使用的 web/rpc starter 已包含 `GrayContextWebFilter` 与 `ContextPropagation` 过滤器（升级即自动生效）
- [ ] **网关规则引擎已启动**：网关启动日志出现 `灰度规则监听初始化成功`；若 `infinite.gray.enabled=false`，规则引擎整体未启用
- [ ] **备份当前规则**：

  ```bash
  curl -s http://localhost:9000/gateway/gray/rules | tee gray-rules-backup-$(date +%Y%m%d%H%M%S).json
  ```

  网关侧无写接口，恢复备份 = 在 Nacos 重新发布该 JSON。

- [ ] **观测就绪**：Prometheus 可查询 `gateway_gray_requests_total`；错误率/延迟告警已配置

## 2. 切流（逐步放量）

### 2.1 白名单验证（推荐先行）

先让指定测试账号固定走 v2，其余流量不受影响。在 Nacos 发布：

```json
[
  {
    "serviceId": "infinite-system",
    "enabled": true,
    "fallback": "ALL",
    "versions": [ { "version": "v1", "weight": 100 } ],
    "forceRules": [
      { "headerName": "x-user-id", "headerValues": ["1", "2"], "version": "v2" }
    ]
  }
]
```

验证（白名单命中时响应头回显命中版本）：

```bash
curl -si -H "x-user-id: 1" http://localhost:9000/system/user/list | grep -i x-gray-version
# 期望：x-gray-version: v2
```

验证期建议 `fallback=ALL`：即使 v2 实例异常也不会 404，只回退全量。

### 2.2 逐步放量

在 Nacos 修改 `versions` 权重并发布，建议节奏（每步观察 5-10 分钟再进下一步）：

| 步骤 | v1 权重 | v2 权重 | v2 实际流量（约） |
|------|--------|--------|-----------------|
| 1 | 99 | 1 | 1% |
| 2 | 95 | 5 | 5% |
| 3 | 80 | 20 | 20% |
| 4 | 50 | 50 | 50% |
| 5 | 0 | 100 | 100%（全量，见第 3 节） |

每步观察指标：

```promql
# v2 流量速率
sum(rate(gateway_gray_requests_total{serviceId="infinite-system", version="v2"}[5m]))

# 各版本流量分布
sum by (version) (rate(gateway_gray_requests_total{serviceId="infinite-system"}[5m]))
```

同时观察业务错误率、P95 延迟与日志告警；异常立即回滚（第 4 节）。

**STRICT 服务注意**：`fallback=STRICT` 的服务，规则中 v2 有权重的每一刻都必须有在线的 v2 实例—规则指向 v2 而实例全部下线/宕机时，命中 v2 的请求直接 404/503，且**不产生灰度指标**（监控上只会看到流量消失而非报错计数）。

## 3. 全量

v2 权重到 100 后：

1. 观察至少一个完整业务周期（建议 24h）确认稳定
2. **下线 v1 旧实例前，先处理规则**（顺序很重要）：
   - `fallback=STRICT` 的服务：**先把规则中的 v1 权重移除（或删除该服务规则），再下线 v1 实例**—规则仍引用 v1 而实例已下线时，命中 v1 的请求会 404/503
   - `fallback=ALL` 的服务：规则引用 v1 但实例下线时自动回退全量实例，不会失败，但建议同步清理规则
3. 规则清理三选一：
   - 保留只含 v2 的规则（继续显式约束版本）
   - 删除该服务的规则条目（退回"无规则 = 不筛选版本"）
   - 发布空内容/空数组清空全部规则—**作用于该 dataId 下所有服务**，确认无其他服务在灰度中再使用

## 4. 回滚

**回滚 = 在 Nacos 发布新规则**，监听器秒级生效，无需重启网关、无需回滚代码。

| 场景 | 操作 |
|------|------|
| v2 异常，立即止血 | 该服务规则中删除 v2 条目（或将其 weight 改为 0，保留 v1:100），发布 |
| 白名单验证失败 | 删除对应 `forceRules` 条目，发布 |
| 整体退出灰度 | 恢复发布前备份的规则 JSON；或发布空内容清空全部规则（影响所有服务，谨慎） |
| 误发布非法 JSON | 无需补救动作：解析失败自动**保留旧规则**（网关日志 `[GrayRule] 规则解析失败，保留旧规则`），修正 JSON 后重新发布即可 |

**关键顺序（STRICT 服务）**：灰度实例下线/缩容前，务必先改规则移除 v2 权重—规则还指向 v2 而实例已下线时，命中 v2 的请求会 404/503。ALL 服务无此问题（自动回退全量实例）。

回滚后验证：

```bash
# 规则已更新
curl -s http://localhost:9000/gateway/gray/rules

# 命中版本验证：规则删除后请求不再携带 x-gray-version 头；
# 保留 v1 规则时回显 x-gray-version: v1
curl -si http://localhost:9000/system/user/list | grep -i x-gray-version
```

## 5. 故障排查

**三层定位法**：响应头 `x-gray-version`（本次实际命中版本）-> `GET /gateway/gray/rules`（当前生效规则）-> Nacos 控制台（实例 `metadata.version`）。

| 现象 | 可能原因 | 排查步骤 |
|------|---------|---------|
| 请求打到错误版本 | 规则权重/白名单与预期不符；实例 metadata 缺失或值不符 | 按三层定位法逐层核对；权重随机有波动，多请求几次看分布 |
| 请求 404/503（STRICT 拒绝） | 决策版本无在线实例 | 网关日志搜 `严格模式下没有版本`；确认对应版本实例在线；注意 404 路径**不产生灰度指标** |
| 指标里看不到某版本 | 该服务无规则/未启用（无决策不打点）；或请求全被 STRICT 拒绝 | `/gateway/gray/rules` 确认规则存在且 `enabled=true` |
| 规则发布后不生效 | 发布了非法 JSON（保留旧规则）或非法条目被丢弃 | 网关日志搜 `规则解析失败` / `丢弃非法规则` / `规则刷新完成：生效 X 条，丢弃 Y 条`；校验 JSON 语法与字段类型 |
| Dubbo 调用没走灰度实例 | 消费端未配置 `loadbalance: infiniteGray`；provider 未标 `gray-version`；链路上某服务 starter 未升级（attachment 断链） | 逐跳确认：消费端配置 -> provider URL 参数 `gray-version` -> 各服务 starter 版本 |
| 灰度版本丢失在某一跳 | 该服务未升级 web/rpc starter，未解析 `x-gray-version` 或未透传 attachment | 从入口开始核对每跳响应/日志；Dubbo 侧无匹配时**回退全量 provider**（宽松），不会报错 |
| dataId/group 改了不生效 | 网关按启动时的 `infinite.gray.dataId/group` 配置监听 | 确认网关侧配置与 Nacos 发布目标一致（改配置需重启网关） |
| 请求打进本地开发实例 | tag 过滤：带 tag 请求无匹配实例时回退全量 | 确认请求 `tag` 头与实例 tag；无匹配回退全量是既定行为 |

## 附录：常用命令

```bash
# 查询当前生效规则（只读）
curl -s http://localhost:9000/gateway/gray/rules

# 显式指定版本验证（显式 header 优先级最高，且不受 STRICT 影响）
curl -si -H "version: v2" http://localhost:9000/system/user/list | grep -i x-gray-version

# 查看普通请求命中的版本（规则引擎决策）
curl -si http://localhost:9000/system/user/list | grep -i x-gray-version
```

规则 JSON 字段说明与完整示例见 [README 第 9.2 节](../README.md#92-规则配置nacos)。
