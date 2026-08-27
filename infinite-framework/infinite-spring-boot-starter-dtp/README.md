# infinite-spring-boot-starter-dtp 开发文档

> 基于 Spring Boot 4.0 + Spring Cloud 2025.1.0 的轻量级动态线程池管理组件，参照 dynamic-tp 核心能力实现，简化代码聚焦四大功能：动态参数修改、实时监控告警、指标采集对接 Grafana、三方中间件线程池纳管。

## 目录

- [1. 项目概述](#1-项目概述)
- [2. 架构设计](#2-架构设计)
- [3. 核心代码说明](#3-核心代码说明)
  - [3.1 配置层](#31-配置层)
  - [3.2 执行器层](#32-执行器层)
  - [3.3 注册中心](#33-注册中心)
  - [3.4 刷新器层](#34-刷新器层)
  - [3.5 监控告警层](#35-监控告警层)
  - [3.6 指标采集层](#36-指标采集层)
  - [3.7 三方适配器层](#37-三方适配器层)
  - [3.8 自动装配](#38-自动装配)
- [4. 配置示例](#4-配置示例)
- [5. 使用指南](#5-使用指南)
- [6. 扩展指南](#6-扩展指南)

---

## 1. 项目概述

### 1.1 背景

线程池是 Java 后端处理并发任务的核心组件，但 JDK 原生 `ThreadPoolExecutor` 存在以下痛点：

- **参数静态**：corePoolSize / maximumPoolSize 等参数创建后无法根据流量动态调整
- **队列容量固定**：`LinkedBlockingQueue` 一旦创建容量不可变，无法适应流量峰谷
- **无监控**：线程池运行状态（活跃度、队列堆积、拒绝次数）无采集机制
- **无告警**：队列溢出、任务拒绝等异常无主动通知
- **三方线程池黑盒**：Tomcat / Dubbo / RocketMQ 内部线程池无法统一纳管

### 1.2 核心能力

| 能力 | 说明 |
|---|---|
| **动态参数修改** | 配置中心（Nacos）或本地配置变更后，实时调整 core/max/keepAlive/queueCapacity/rejectHandler，无需重启 |
| **实时监控告警** | 定时检查线程池运行指标，触发阈值时推送告警到钉钉/企微/飞书/Webhook |
| **指标采集对接 Grafana** | 通过 Micrometer 将指标暴露到 `/actuator/prometheus`，Grafana 直接拉取做大盘监控 |
| **三方中间件纳管** | Tomcat / Dubbo / RocketMQ 内部线程池统一纳管、监控、动态刷新 |

### 1.3 技术栈

- Spring Boot 4.0.0
- Spring Cloud 2025.1.0
- Spring Cloud Alibaba 2025.1.0.0（Nacos，optional）
- Micrometer + Prometheus（optional）
- JDK 17+

### 1.4 包结构

```
io.adana.infinite.dtp
├── adapter          # 三方中间件适配器
├── annotation       # @DynamicTp 注解
├── aware            # 任务生命周期感知管理器
├── config           # 配置属性 + 自动装配
├── domain           # 枚举（JRE 版本、队列类型）
├── exception        # 异常定义
├── executor         # 线程池执行器（common/eager/ordered/scheduled/priority）
│   ├── eager        # EagerDtpExecutor：任务优先于队列
│   ├── priority     # PriorityDtpExecutor：优先级任务
│   └── support      # 执行器支撑类（选择器、代理、有序接口）
├── metrics          # 指标采集器（micrometer/logging/composite）
├── monitor          # 监控器 + 告警管理器 + 指标快照
├── notifier         # 通知器（钉钉/企微/飞书/Webhook）+ 报警项定义
├── queque           # 可变容量队列（ResizableLinkedBlockingQueue 等）
├── refresher        # 配置刷新器（Nacos / Environment）
├── registry         # 线程池注册中心
├── spring           # BeanPostProcessor 自动纳管
├── stat             # 运行统计计数器 + 任务包装器
├── support          # ExecutorWrapper / TaskWrapper / RejectHandlerGetter
├── task             # DtpRunnable 任务包装
└── util             # 工具类（JSON、钉钉加签、执行器工具）
```

---

## 2. 架构设计

### 2.1 整体架构图

```
┌─────────────────────────────────────────────────────────────────────┐
│                        配置源                                        │
│  ┌──────────┐    ┌──────────────┐    ┌────────────────────┐         │
│  │  Nacos   │    │ application  │    │ /actuator/refresh  │         │
│  │ 配置中心  │    │   .yml       │    │     端点           │         │
│  └────┬─────┘    └──────┬───────┘    └─────────┬──────────┘         │
│       │                 │                      │                    │
└───────┼─────────────────┼──────────────────────┼────────────────────┘
        ↓                 ↓                      ↓
┌───────────────────────────────────────────────────────────────────────┐
│                      刷新器层 (Refresher)                              │
│  ┌──────────────┐         ┌──────────────────────┐                   │
│  │NacosRefresher│         │EnvironmentRefresher  │                   │
│  │监听配置变更   │         │监听 EnvironmentChange│                   │
│  └──────┬───────┘         └──────────┬───────────┘                   │
│         └──────────┬─────────────────┘                               │
└─────────────────────┼─────────────────────────────────────────────────┘
                      ↓ YAML → Binder → DtpProperties
┌───────────────────────────────────────────────────────────────────────┐
│                    注册中心 (DtpRegistry)                              │
│  ConcurrentHashMap<String, ExecutorWrapper>                           │
│  ┌─────────────────────────────────────────────────────────────┐     │
│  │ refresh(props): 比对参数 → ThreadPoolExecutor 原生 setter   │     │
│  │ 处理 JDK-7153400: 先调小者再调大者                          │     │
│  │ 仅 ResizableLinkedBlockingQueue 支持容量动态调整            │     │
│  └─────────────────────────────────────────────────────────────┘     │
└───────────────────────────┬───────────────────────────────────────────┘
                            ↑ register
┌───────────────────────────┼───────────────────────────────────────────┐
│                  线程池来源                                            │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────────────────┐    │
│  │DtpBean       │  │@DynamicTp    │  │ DtpAdapterRegistrar      │    │
│  │PostProcessor │  │ 标注的 Bean  │  │ 三方适配器注册            │    │
│  │自动纳管       │  │              │  │ Tomcat/Dubbo/RocketMQ   │    │
│  └──────────────┘  └──────────────┘  └──────────────────────────┘    │
└───────────────────────────────────────────────────────────────────────┘

┌───────────────────────────────────────────────────────────────────────┐
│                    监控告警层 (DtpMonitor)                             │
│  ScheduledExecutorService 每 5s 执行一轮                              │
│  ┌─────────────────────────────────────────────────────────────┐     │
│  │ 1. 遍历 DtpRegistry 采集 ThreadPoolStats 快照               │     │
│  │ 2. AlarmManager 检查阈值（liveness/capacity/reject/timeout）│     │
│  │ 3. 命中阈值 + 过静默期 → 触发告警                           │     │
│  │ 4. MetricsCollector 推送指标                                │     │
│  │ 5. 重置窗口计数器                                           │     │
│  └─────────────────────────────────────────────────────────────┘     │
│         ↓ 告警                            ↓ 指标                      │
│  ┌──────────────┐                ┌──────────────────────────────┐   │
│  │NotifierFactory│               │MetricsCollectorComposite     │   │
│  │分发到平台      │               │ ├ MicrometerCollector        │   │
│  │钉钉/企微/飞书  │               │ │  → /actuator/prometheus    │   │
│  │/Webhook       │               │ │  → Grafana 拉取            │   │
│  └──────────────┘                │ └ LoggingCollector           │   │
│                                  │    → 日志文件 → ELK          │   │
│                                  └──────────────────────────────┘   │
└───────────────────────────────────────────────────────────────────────┘
```

### 2.2 核心数据流

**配置变更 → 实时生效链路**：

```
Nacos 配置变更 / yml 热更新 / actuator refresh
    ↓
Refresher.receiveConfigInfo / onEnvironmentChange
    ↓
AbstractRefresher.doRefresh: YAML → MapConfigurationPropertySource → Binder → DtpProperties
    ↓
DtpRegistry.refresh(props): 比对新旧参数
    ↓
ThreadPoolExecutor.setCorePoolSize / setMaximumPoolSize / setKeepAliveTime
ResizableLinkedBlockingQueue.setCapacity
    ↓
core/max/keepAlive/queueCapacity/rejectHandler 实时生效
```

**监控告警链路**：

```
DtpExecutor.execute(task)
    ↓
getEnhancedTask(task): StatTaskWrapper.wrap（最内层，记录提交时间）
    ↓                   + 用户 TaskWrapper 链（外层，洋葱模型）
run(): 检查排队超时 / 执行超时（try-finally）
RejectHandlerProxy: 拒绝时累计拒绝次数
    ↓
DtpStat (LongAdder 计数器，持有于 DtpExecutor)
    ↓
ExecutorWrapper.getDtpStat() 暴露
    ↓
DtpMonitor 每 5s 读取 → ThreadPoolStats 快照
    ↓
AlarmManager 检查阈值 → 命中 → Notifier 推送 → resetWindow 重置窗口
```

### 2.3 关键设计决策

| 决策点 | 选择 | 原因 |
|---|---|---|
| 队列实现 | `ResizableLinkedBlockingQueue`（capacity 非 final） | 原生 LinkedBlockingQueue 的 capacity 是 final，无法动态调整 |
| poolSize 刷新顺序 | 先调小者再调大者 | 规避 JDK-7153400：corePoolSize > maximumPoolSize 时抛异常 |
| 配置绑定 | `Binder` + `MapConfigurationPropertySource` | Spring Boot 4 的 `Binder.of()` 不存在，需用 MapConfigurationPropertySource |
| Nacos API | `NacosConfigManager.getConfigService()` | 2025.1.0.0 版本方法名，非旧的 `getNacosConfigService()` |
| 软依赖隔离 | `@ConditionalOnClass(name=...)` + `ObjectProvider` | Nacos / spring-cloud-context / micrometer-prometheus 均 optional，不存在时跳过装配 |
| 指标暴露 | Gauge + AtomicLong 持有引用 | 避免 Gauge 重复注册异常，通过更新 AtomicLong 值动态反映最新指标 |
| Tomcat 线程池 | 仅参数刷新，不纳入统一监控 | StandardThreadExecutor 不继承 ThreadPoolExecutor，无法放入 ExecutorWrapper |
| 事件监听 | `@EventListener(ApplicationEvent)` + 反射判断类名 | 避免 TomcatAdapter 编译期依赖 spring-boot-web-server 模块 |

---

## 3. 核心代码说明

### 3.1 配置层

#### DtpProperties

`@ConfigurationProperties(prefix = "dtp")` 全局配置入口。

```java
@Data
@ConfigurationProperties(prefix = "dtp")
public class DtpProperties {
    private boolean enabled = true;              // 总开关
    private boolean enabledCollect = true;       // 是否启用指标采集
    private int monitorInterval = 5;             // 监控周期（秒）
    private List<String> collectorTypes;         // 采集器类型：micrometer / logging
    private List<NotifyPlatform> platforms;      // 报警平台列表
    private List<DtpExecutorProps> executors;    // 自建线程池配置
    private DtpExecutorProps tomcatTp;           // Tomcat 纳管配置
    private DtpExecutorProps dubboTp;            // Dubbo 纳管配置
    private DtpExecutorProps rocketMqTp;         // RocketMQ 纳管配置
}
```

#### DtpExecutorProps

单个线程池的配置项，包含核心参数、队列、拒绝策略、超时、通知等。

关键字段：
- `queueType`：默认 `VariableLinkedBlockingQueue`，必须用可变队列才能动态调容量
- `rejectedHandlerType`：支持简单名（`AbortPolicy`）和全限定类名
- `notifyItems`：报警项列表，每个项含 type / threshold / count / silencePeriod
- `autoCreate`：true 时由 starter 自动创建线程池 Bean

#### NotifyPlatform

报警平台配置，支持钉钉（含加签 secret）、企微、飞书、通用 Webhook。

### 3.2 执行器层

#### DtpExecutor

核心执行器，继承 `ThreadPoolExecutor`，扩展以下能力：

```java
public class DtpExecutor extends ThreadPoolExecutor {
    protected String threadPoolName;
    private List<TaskWrapper> taskWrappers;       // 用户任务包装器（MDC 等，外层）
    private final StatTaskWrapper statTaskWrapper; // 内置统计包装器（最内层）
    private final DtpStat dtpStat;                 // 运行统计计数器
    private List<NotifyItem> notifyItems;         // 报警项
    private long runTimeout;                       // 执行超时阈值（毫秒）
    private long queueTimeout;                     // 排队超时阈值（毫秒）

    @Override
    public void execute(Runnable command) {
        command = getEnhancedTask(command);        // StatTaskWrapper + 用户 TaskWrapper 链
        super.execute(command);
    }

    // 统计逻辑由 StatTaskWrapper.wrap() 内的 try-finally 完成：
    //   - 排队超时：startTime - submitTime > queueTimeout
    //   - 执行超时：System.nanoTime() - startTime > runTimeout
    // 拒绝计数由 RejectHandlerProxy 在委托原始拒绝策略前累加。
    // DtpMonitor / AlarmManager 通过 getDtpStat() 读取并周期性 resetWindow()。
}
```

#### 执行器类型

| 类型 | 类 | 特点 |
|---|---|---|
| common | DtpExecutor | 标准 ThreadPoolExecutor |
| eager | EagerDtpExecutor | 任务优先于队列，队列满才创建新线程 |
| ordered | OrderedDtpExecutor | 按 hashKey 路由到子执行器，保证同 key 串行 |
| scheduled | ScheduledDtpExecutor | 支持延迟/周期调度 |
| priority | PriorityDtpExecutor | 支持 PriorityRunnable/PriorityCallable |

#### VariableLinkedBlockingQueue

可变容量队列，`capacity` 字段非 final，通过 `setCapacity()` 动态调整：

```java
public class VariableLinkedBlockingQueue<E> extends AbstractQueue<E> {
    private volatile int capacity;  // 非 final，可动态修改

    public void setCapacity(int capacity) {
        this.capacity = capacity;
        signalNotFull();  // 扩容时唤醒阻塞的生产者
    }
}
```

### 3.3 注册中心

#### DtpRegistry

ConcurrentHashMap 持有所有线程池，核心方法：

```java
public class DtpRegistry {
    private static final Map<String, ExecutorWrapper> EXECUTOR_REGISTRY = new ConcurrentHashMap<>();

    // 注册
    public static void registerExecutor(ExecutorWrapper wrapper, String source);

    // 刷新（配置变更时调用）
    public static void refresh(DtpProperties properties) {
        properties.getExecutors().forEach(props -> {
            ExecutorWrapper wrapper = EXECUTOR_REGISTRY.get(props.getThreadPoolName());
            refresh(wrapper, props);
        });
    }

    // 核心刷新逻辑：处理 JDK-7153400
    private static void doRefreshPoolSize(ThreadPoolExecutor executor, DtpExecutorProps props) {
        if (props.getMaximumPoolSize() < executor.getMaximumPoolSize()) {
            // 先调小 core，再调小 max
            executor.setCorePoolSize(props.getCorePoolSize());
            executor.setMaximumPoolSize(props.getMaximumPoolSize());
        } else {
            // 先调大 max，再调大 core
            executor.setMaximumPoolSize(props.getMaximumPoolSize());
            executor.setCorePoolSize(props.getCorePoolSize());
        }
    }
}
```

#### ExecutorWrapper

统一封装 DtpExecutor 与普通 ThreadPoolExecutor 的元数据（名称、别名、报警项、平台关联等），供注册中心持有、刷新器更新、监控器读取。

#### DtpBeanPostProcessor

`BeanPostProcessor`，扫描容器中所有 `DtpExecutor` / `ThreadPoolExecutor` 类型的 Bean，自动注册到 `DtpRegistry`。

### 3.4 刷新器层

#### Refresher 接口

```java
public interface Refresher {
    void start();     // 注册配置监听
    String name();    // 刷新器名称
}
```

#### AbstractRefresher

封装通用刷新流程：

```java
public abstract class AbstractRefresher implements Refresher {
    protected void doRefresh(String configText) {
        DtpProperties newProps = resolveProperties(configText);  // YAML → Binder
        DtpRegistry.refresh(newProps);                           // 调注册中心刷新
    }

    protected DtpProperties resolveProperties(String yamlText) {
        YamlPropertiesFactoryBean factory = new YamlPropertiesFactoryBean();
        factory.setResources(new ByteArrayResource(yamlText.getBytes()));
        Properties properties = factory.getObject();
        MapConfigurationPropertySource ps = new MapConfigurationPropertySource(properties);
        Binder binder = new Binder(ps);
        DtpProperties target = new DtpProperties();
        binder.bind("dtp", Bindable.ofInstance(target));
        return target;
    }
}
```

#### NacosRefresher

```java
public class NacosRefresher extends AbstractRefresher {
    public void start() {
        nacosConfigManager.getConfigService().addListener(dataId, group, new Listener() {
            public void receiveConfigInfo(String configInfo) {
                doRefresh(configInfo);  // Nacos 配置变更 → 刷新
            }
            public Executor getExecutor() { return CALLBACK_EXECUTOR; }
        });
    }
}
```

#### EnvironmentRefresher

监听 Spring Cloud 的 `EnvironmentChangeEvent`，变更 key 含 `infinite.dtp.` 前缀时重新绑定并刷新。适用于本地 yml 热更新和 `/actuator/refresh` 端点。

### 3.5 监控告警层

#### 统计层

采用装饰器（TaskWrapper）模式，将统计逻辑内置为最内层包装器，用户自定义包装器在外层包裹，形成洋葱模型，可自由扩展（如 MDC 透传、链路追踪）而无需修改核心代码。

- **DtpStat**：LongAdder 计数器，记录 reject/runTimeout/queueTimeout（窗口计数 + 累计 reject），持有于 `DtpExecutor`
- **StatTaskWrapper**：内置 `TaskWrapper`，`wrap()` 时捕获提交时间，`run()` 内用 try-finally 检测排队/执行超时并累加计数
- **RejectHandlerProxy**：拒绝策略代理，在委托原始拒绝策略前累加拒绝计数

```java
public class StatTaskWrapper implements TaskWrapper {
    public Runnable wrap(Runnable runnable) {
        long submitTime = System.nanoTime();        // 提交时刻
        return () -> {
            long startTime = System.nanoTime();     // 开始执行时刻
            if (queueTimeout > 0 && (startTime - submitTime) > queueTimeout) {
                stat.incQueueTimeoutCount();        // 排队超时
            }
            try {
                runnable.run();
            } finally {
                if (runTimeout > 0 && (System.nanoTime() - startTime) > runTimeout) {
                    stat.incRunTimeoutCount();      // 执行超时
                }
            }
        };
    }
}

// 拒绝计数：RejectHandlerProxy 在 setRejectHandler 阶段包装原始拒绝策略
public void rejectedExecution(Runnable r, ThreadPoolExecutor executor) {
    dtpStat.incRejectCount();
    delegate.rejectedExecution(r, executor);
}
```

#### DtpMonitor

```java
public class DtpMonitor {
    public void start() {
        scheduler.scheduleWithFixedDelay(this::run, interval, interval, TimeUnit.SECONDS);
    }

    private void run() {
        for (ExecutorWrapper wrapper : DtpRegistry.getAllExecutors().values()) {
            ThreadPoolStats stats = collect(wrapper);  // 采集指标快照
            alarmManager.checkAlarm(wrapper, stats);   // 告警检查
            metricsCollector.collect(stats);           // 指标推送
            alarmManager.resetWindow(wrapper);         // 重置窗口
        }
    }
}
```

#### AlarmManager

```java
public class AlarmManager {
    // 阈值检查 + 静默期防抖
    public void checkAlarm(ExecutorWrapper wrapper, ThreadPoolStats stats) {
        for (NotifyItem item : wrapper.getNotifyItems()) {
            String desc = buildDesc(type, stats, item);  // 检查阈值
            if (desc != null && shouldAlarm(wrapper, item, type)) {  // 检查静默期
                triggerAlarm(wrapper, stats, item, type, desc);       // 推送
            }
        }
    }
}
```

报警类型（NotifyItemEnum）：
- `liveness`：活跃度 = activeCount / maximumPoolSize * 100，阈值百分比
- `capacity`：队列使用率 = queueSize / queueCapacity * 100，阈值百分比
- `reject`：拒绝次数，阈值次数
- `run_timeout`：执行超时次数，阈值次数
- `queue_timeout`：排队超时次数，阈值次数

#### Notifier

| 平台 | 类 | 消息格式 | 特性 |
|---|---|---|---|
| 钉钉 | DingNotifier | Markdown | HMAC-SHA256 加签 |
| 企业微信 | WechatNotifier | Markdown | - |
| 飞书 | LarkNotifier | 交互卡片 | - |
| 通用 | WebhookNotifier | JSON | 直接 POST AlarmMessage |

所有通知器继承 `AbstractNotifier`，使用 `java.net.http.HttpClient` 发送 HTTP 请求。

### 3.6 指标采集层

#### MetricsCollector 接口

```java
public interface MetricsCollector {
    String type();
    void collect(ThreadPoolStats stats);
}
```

#### MicrometerCollector

将指标注册到 `MeterRegistry`，标签 `thread_pool_name`，通过 AtomicLong 持有 Gauge 引用动态更新：

```java
public class MicrometerCollector implements MetricsCollector {
    private void gauge(String tpName, String metric, long value, Iterable<Tag> tags) {
        AtomicLong holder = gaugeValues.computeIfAbsent(tpName + ":" + metric, k -> {
            AtomicLong v = new AtomicLong(value);
            meterRegistry.gauge("dtp." + metric, tags, v);  // 首次注册
            return v;
        });
        holder.set(value);  // 后续直接更新值，Gauge 自动读取
    }
}
```

暴露的 Prometheus 指标（均带 `thread_pool_name` 标签）：
- `dtp_active_count` / `dtp_pool_size` / `dtp_largest_pool_size`
- `dtp_core_pool_size` / `dtp_maximum_pool_size`
- `dtp_queue_size` / `dtp_queue_capacity` / `dtp_queue_remaining_capacity`
- `dtp_current_load` / `dtp_queue_capacity_usage`
- `dtp_completed_task_count` / `dtp_task_count`
- `dtp_reject_count` / `dtp_run_timeout_count` / `dtp_queue_timeout_count`

#### MetricsCollectorComposite

组合模式，按 `infinite.dtp.collector-types` 配置聚合多个采集器。`@Primary` 注解确保 `DtpMonitor` 注入的是组合采集器。

### 3.7 三方适配器层

#### DtpAdapter 接口

```java
public interface DtpAdapter {
    String name();
    ExecutorWrapper getExecutorWrapper();  // 获取内部线程池
    void refresh(DtpExecutorProps props);   // 刷新参数
}
```

#### 适配器实现

| 适配器 | 纳管对象 | 获取方式 | 刷新方式 |
|---|---|---|---|
| TomcatAdapter | StandardThreadExecutor | 反射监听 WebServerInitializedEvent → Tomcat → Connector → ProtocolHandler → executor | 反射 setMaxThreads / setMinSpareThreads |
| DubboAdapter | DubboProtocol 内部 ThreadPoolExecutor | 反射 DubboProtocol.getDefaultServer().getExecutorService() | 标准 ThreadPoolExecutor setter（委托 DtpRegistry） |
| RocketMqAdapter | DefaultMQPushConsumer 的 consumeExecutor | 从容器获取 Bean → 反射 consumeMessageService.consumeExecutor | 标准 ThreadPoolExecutor setter（委托 DtpRegistry） |

> **注意**：Tomcat 的 StandardThreadExecutor 不继承 ThreadPoolExecutor，无法纳入统一监控采集，仅支持参数刷新。Dubbo / RocketMQ 的线程池是标准 ThreadPoolExecutor，可完整监控。

#### DtpAdapterRegistrar

`@PostConstruct` 时遍历所有适配器：
1. 绑定 RocketMQ 消费者实例（从容器查找 `DefaultMQPushConsumer` Bean）
2. 调用 `getExecutorWrapper()` 获取内部线程池
3. 非 null 则注册到 `DtpRegistry`
4. 若配置中指定了对应中间件参数，触发刷新

### 3.8 自动装配

#### DtpAutoConfiguration

`@Configuration` + `@EnableConfigurationProperties(DtpProperties.class)`，装配所有组件：

| Bean | 条件 | 说明 |
|---|---|---|
| DtpRegistry | `@ConditionalOnMissingBean` | 注册中心 |
| DtpBeanPostProcessor | 无条件 | 自动纳管线程池 Bean |
| NacosRefresher | `@ConditionalOnClass(NacosConfigManager)` | Nacos 配置监听 |
| EnvironmentRefresher | `@ConditionalOnClass(EnvironmentChangeEvent)` | Spring Environment 监听 |
| DtpRefresherStarter | 无条件 | `@PostConstruct` 启动所有刷新器 |
| DingNotifier / WechatNotifier / LarkNotifier / WebhookNotifier | `@ConditionalOnMissingBean` | 四个平台通知器 |
| NotifierFactory | 无条件 | 通知器工厂 |
| AlarmManager | 无条件 | 告警管理器 |
| DtpMonitor | 无条件 | 监控器 |
| DtpMonitorLifecycle | 无条件 | `@PostConstruct`/`@PreDestroy` 生命周期 |
| MicrometerCollector | `@ConditionalOnClass(MeterRegistry)` | Micrometer 采集器 |
| LoggingCollector | `@ConditionalOnMissingBean` | 日志采集器 |
| MetricsCollectorComposite | `@Primary` | 组合采集器 |
| TomcatAdapter | `@ConditionalOnClass(StandardThreadExecutor)` | Tomcat 适配器 |
| DubboAdapter | `@ConditionalOnClass(DubboProtocol)` | Dubbo 适配器 |
| RocketMqAdapter | `@ConditionalOnClass(DefaultMQPushConsumer)` | RocketMQ 适配器 |
| DtpAdapterRegistrar | 无条件 | 适配器注册器 |

自动装配注册文件：`META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`

---

## 4. 配置示例

### 4.1 完整配置

```yaml
infinite.dtp:
  # 基础配置
  enabled: true                    # 总开关，默认 true
  enabled-banner: true             # 启动 banner
  enabled-collect: true            # 是否启用指标采集
  monitor-interval: 5              # 监控周期（秒）
  collector-types:                 # 采集器类型，未配置则全部启用
    - micrometer
    - logging

  # Nacos 配置中心（可选）
  nacos:
    data-id: dtp                   # Nacos 中的 dataId
    group: DEFAULT_GROUP           # Nacos 中的 group

  # 报警平台
  platforms:
    - platform: ding               # 钉钉
      platform-id: ding-default
      webhook: https://oapi.dingtalk.com/robot/send?access_token=xxx
      secret: SECxxx               # 加签密钥
      receivers: 18888888888,19999999999  # @ 的手机号
      timeout: 5000
    - platform: wechat             # 企业微信
      platform-id: wechat-default
      webhook: https://qyapi.weixin.qq.com/cgi-bin/webhook/send?key=xxx
    - platform: lark               # 飞书
      platform-id: lark-default
      webhook: https://open.feishu.cn/open-apis/bot/v2/hook/xxx
    - platform: webhook            # 通用 Webhook
      platform-id: webhook-default
      webhook: https://your-domain.com/api/notify

  # 自建线程池
  executors:
    - thread-pool-name: orderExecutor
      thread-pool-alias-name: 订单线程池
      executor-type: common
      thread-name-prefix: order-
      core-pool-size: 2
      maximum-pool-size: 8
      queue-capacity: 200
      queue-type: VariableLinkedBlockingQueue   # 必须用可变队列
      keep-alive-time: 60
      unit: seconds
      rejected-handler-type: CallerRunsPolicy
      allow-core-thread-time-out: false
      pre-start-all-core-threads: false
      run-timeout: 5000            # 执行超时（毫秒），0 不检测
      queue-timeout: 2000          # 排队超时（毫秒），0 不检测
      try-interrupt: false         # 超时是否中断线程
      wait-for-tasks-to-complete-on-shutdown: true
      await-termination-seconds: 3
      notify-enabled: true
      platform-ids:                # 关联报警平台
        - ding-default
        - lark-default
      notify-items:                # 报警项
        - type: liveness           # 活跃度报警
          threshold: 80            # 阈值 80%
          silence-period: 120      # 静默 120 秒
        - type: capacity           # 队列容量报警
          threshold: 80
          silence-period: 120
        - type: reject             # 拒绝次数报警
          count: 5                 # 5 次触发
          silence-period: 60
        - type: run_timeout        # 执行超时报警
          count: 3
        - type: queue_timeout      # 排队超时报警
          count: 3
      auto-create: true            # starter 自动创建

    - thread-pool-name: msgExecutor
      executor-type: ordered       # 有序线程池
      thread-name-prefix: msg-
      core-pool-size: 4
      maximum-pool-size: 16
      queue-capacity: 500
      queue-type: VariableLinkedBlockingQueue

  # Tomcat 纳管
  tomcat-tp:
    core-pool-size: 10             # minSpareThreads
    maximum-pool-size: 200         # maxThreads

  # Dubbo 纳管
  dubbo-tp:
    core-pool-size: 10
    maximum-pool-size: 200

  # RocketMQ 纳管
  rocket-mq-tp:
    core-pool-size: 20
    maximum-pool-size: 64
```

### 4.2 最小配置

```yaml
infinite.dtp:
  enabled: true
  enabled-collect: true
  executors:
    - thread-pool-name: orderExecutor
      core-pool-size: 2
      maximum-pool-size: 8
      queue-capacity: 200
```

未配置 `notifyItems` 时，`NotifyHelper` 自动填充默认报警项：活跃度 70%、队列容量 70%、拒绝 1 次。未配置 `platforms` 时报警静默跳过。

### 4.3 Actuator 端点配置

```yaml
management:
  endpoints:
    web:
      exposure:
        include: prometheus,health,info
  metrics:
    tags:
      application: ${spring.application.name}
```

访问 `http://localhost:8080/actuator/prometheus` 可看到 `dtp_*` 开头的指标。

### 4.4 Grafana 大盘配置

在 Grafana 中创建 Dashboard，Prometheus 数据源查询示例：

```promql
# 活跃线程数
dtp_active_count{thread_pool_name="orderExecutor"}

# 队列使用率
dtp_queue_capacity_usage{thread_pool_name="orderExecutor"}

# 拒绝次数（累计）
dtp_reject_count{thread_pool_name="orderExecutor"}

# 所有线程池活跃度排行
topk(10, dtp_current_load)
```

---

## 5. 使用指南

### 5.1 引入依赖

```xml
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-dtp</artifactId>
    <version>2026.1-SNAPSHOT</version>
</dependency>
```

如需对接 Prometheus Grafana，额外引入：

```xml
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-registry-prometheus</artifactId>
</dependency>
```

### 5.2 方式一：配置声明（推荐）

在 yml 中声明线程池配置，`auto-create: true` 时 starter 自动创建 Bean：

```yaml
infinite.dtp:
  executors:
    - thread-pool-name: orderExecutor
      auto-create: true
      core-pool-size: 2
      maximum-pool-size: 8
```

### 5.3 方式二：代码声明

```java
@Configuration
public class ThreadPoolConfig {

    @Bean
    public DtpExecutor orderExecutor() {
        DtpExecutor executor = new DtpExecutor(
                2, 8,
                new ResizableLinkedBlockingQueue<>(200),
                new NamedThreadFactory("order-"),
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
        executor.setThreadPoolName("orderExecutor");
        executor.setRunTimeout(5000);
        return executor;
    }
}
```

`DtpBeanPostProcessor` 会自动将所有 `DtpExecutor` / `ThreadPoolExecutor` Bean 注册到 `DtpRegistry`。

### 5.4 使用线程池

```java
@Service
public class OrderService {

    @Resource(name = "orderExecutor")
    private DtpExecutor orderExecutor;

    public void processOrder(Order order) {
        orderExecutor.execute(() -> {
            // 业务逻辑
        });
    }
}
```

### 5.5 运行时动态修改

**方式一：Nacos 配置中心**

在 Nacos 中修改 `dtp` dataId 的配置内容，线程池参数秒级生效。

**方式二：本地配置热更新**

```bash
curl -X POST http://localhost:8080/actuator/refresh
```

**方式三：编程式刷新**

```java
DtpExecutorProps props = new DtpExecutorProps();
props.setThreadPoolName("orderExecutor");
props.setCorePoolSize(4);
props.setMaximumPoolSize(16);
props.setQueueCapacity(500);
DtpRegistry.refresh(props);
```

### 5.6 纳管三方中间件

引入对应中间件依赖后，starter 自动检测并纳管：

```xml
<!-- Tomcat（spring-boot-starter-web 自带） -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
</dependency>

<!-- Dubbo -->
<dependency>
    <groupId>org.apache.dubbo</groupId>
    <artifactId>dubbo-spring-boot-starter</artifactId>
</dependency>

<!-- RocketMQ -->
<dependency>
    <groupId>org.apache.rocketmq</groupId>
    <artifactId>rocketmq-spring-boot-starter</artifactId>
</dependency>
```

在 yml 中配置对应参数即可动态刷新：

```yaml
infinite.dtp:
  tomcat-tp:
    core-pool-size: 10
    maximum-pool-size: 200
```

---

## 6. 扩展指南

### 6.1 自定义任务包装器

实现 `TaskWrapper` 接口，注册为 Spring Bean 即可被 `DtpExecutor` 自动应用：

```java
@Component
public class MdcTaskWrapper implements TaskWrapper {
    @Override
    public String name() { return "mdc"; }

    @Override
    public Runnable wrap(Runnable runnable) {
        Map<String, String> context = MDC.getCopyOfContextMap();
        return () -> {
            if (context != null) MDC.setContextMap(context);
            try {
                runnable.run();
            } finally {
                MDC.clear();
            }
        };
    }
}
```

### 6.2 自定义通知平台

实现 `Notifier` 接口或继承 `AbstractNotifier`，注册为 Bean：

```java
@Component
public class SlackNotifier extends AbstractNotifier {
    @Override
    public String platform() { return "slack"; }

    @Override
    protected String buildRequestBody(NotifyPlatform platform, AlarmMessage message) {
        // 构建 Slack 消息格式
        return JsonUtils.toJson(Map.of("text", buildMarkdownContent(message)));
    }
}
```

配置中使用：

```yaml
infinite.dtp:
  platforms:
    - platform: slack
      webhook: https://hooks.slack.com/services/xxx
```

### 6.3 自定义指标采集器

实现 `MetricsCollector` 接口，注册为 Bean：

```java
@Component
public class CustomCollector implements MetricsCollector {
    @Override
    public String type() { return "custom"; }

    @Override
    public void collect(ThreadPoolStats stats) {
        // 推送到自定义后端
    }
}
```

配置中启用：

```yaml
infinite.dtp:
  collector-types:
    - custom
```

### 6.4 自定义适配器

实现 `DtpAdapter` 接口，注册为 Bean，`@ConditionalOnClass` 保证仅在中间件存在时装配：

```java
@Component
@ConditionalOnClass(name = "com.example.Middleware")
public class CustomAdapter implements DtpAdapter {
    @Override
    public String name() { return "custom"; }

    @Override
    public ExecutorWrapper getExecutorWrapper() {
        // 获取中间件内部线程池
    }

    @Override
    public void refresh(DtpExecutorProps props) {
        // 刷新参数
    }
}
```

### 6.5 自定义刷新器

实现 `Refresher` 接口（或继承 `AbstractRefresher`），注册为 Bean，`DtpRefresherStarter` 会自动调用 `start()`：

```java
@Component
public class ApolloRefresher extends AbstractRefresher {
    @Override
    public String name() { return "apollo"; }

    @Override
    public void start() {
        // 注册 Apollo 配置监听
        ConfigService.addListener(configChangeListener);
    }
}
```

---

## 附录

### A. 版本依赖

| 组件 | 版本 |
|---|---|
| Spring Boot | 4.0.0 |
| Spring Cloud | 2025.1.0 |
| Spring Cloud Alibaba | 2025.1.0.0 |
| JDK | 17+ |

### B. 参考项目

- [dynamic-tp](https://github.com/dromara/dynamic-tp)：本组件参照其核心能力实现，简化了多配置中心、多采集器、多中间件适配的完整实现，聚焦核心链路。

### C. FAQ

**Q: 为什么队列容量无法动态调整？**
A: 必须使用 `VariableLinkedBlockingQueue`（对应 `queue-type: VariableLinkedBlockingQueue`），原生 `LinkedBlockingQueue` 的 capacity 是 final 无法修改。

**Q: NacosRefresher 没有生效？**
A: 检查：①classpath 是否有 `spring-cloud-starter-alibaba-nacos-config` 依赖；②Nacos 中 `dtp` dataId 的配置是否存在；③`dtp.nacos.data-id` 和 `dtp.nacos.group` 是否匹配。

**Q: `/actuator/prometheus` 看不到 dtp 指标？**
A: 检查：①是否引入 `micrometer-registry-prometheus`；②`management.endpoints.web.exposure.include` 是否包含 `prometheus`；③`dtp.enabled-collect` 是否为 `true`；④是否有线程池被注册到 DtpRegistry（无线程池则无指标）。

**Q: Tomcat 线程池参数修改后没生效？**
A: Tomcat 的 `StandardThreadExecutor` 通过反射调用 `setMaxThreads`，部分版本可能在下次创建线程时才生效。建议通过 JMX 验证：`Tomcat:type=ThreadPool,name="http-nio-*"`。
