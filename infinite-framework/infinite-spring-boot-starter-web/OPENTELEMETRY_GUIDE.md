# OpenTelemetry 链路追踪集成指南

## 📖 概述

本模块集成了 OpenTelemetry，为所有基于 `infinite-spring-boot-starter-web` 的应用提供分布式链路追踪能力。

### 适用场景

✅ **所有依赖 web starter 的应用**：
- `infinite-admin`（管理后台）
- `infinite-gateway`（API 网关）
- 其他任何使用 Web 层的应用

---

## 🔧 依赖说明

已自动包含以下 OpenTelemetry 依赖：

```xml
<!-- OpenTelemetry API -->
<dependency>
    <groupId>io.opentelemetry</groupId>
    <artifactId>opentelemetry-api</artifactId>
</dependency>

<!-- OpenTelemetry SDK -->
<dependency>
    <groupId>io.opentelemetry</groupId>
    <artifactId>opentelemetry-sdk</artifactId>
</dependency>

<!-- OTLP Exporter (发送到 Jaeger/Zipkin/Tempo 等) -->
<dependency>
    <groupId>io.opentelemetry</groupId>
    <artifactId>opentelemetry-exporter-otlp</artifactId>
</dependency>
```

---

## ⚙️ 配置说明

### 启用 OpenTelemetry

在 `application.yml` 中添加：

```yaml
opentelemetry:
  enabled: true
  # OTLP gRPC endpoint (默认 4317)
  endpoint: http://localhost:4317

spring:
  application:
    name: infinite-admin # your-service-name
```

### 常见 Trace Backend 配置

#### 1. Jaeger（开发环境推荐）

```bash
docker run -d --name jaeger \
  -e COLLECTOR_OTLP_ENABLED=true \
  -p 16686:16686 \
  -p 4317:4317 \
  jaegertracing/all-in-one:latest
```

访问 UI: http://localhost:16686

#### 2. Zipkin

```bash
docker run -d --name zipkin \
  -p 9411:9411 \
  -p 4317:4317 \
  openzipkin/zipkin:latest
```

访问 UI: http://localhost:9411

#### 3. Grafana Tempo + OTEL Collector（生产环境）

需要部署 OpenTelemetry Collector 作为中间层。

---

## 💻 代码使用

### 获取 TraceId

使用 `TraceUtils.getTraceId()` 方法（已自动适配 OpenTelemetry）：

```java
import io.adana.infinite.framework.common.utils.TraceUtils;

String traceId = TraceUtils.getTraceId();
log.info("Current trace ID: {}", traceId);
```

**应用场景**：
- API 访问日志（`ApiAccessLogFilter` 自动调用）
- 操作日志（`OperateLogRecordServiceImpl` 自动调用）
- 异常日志（`GlobalExceptionHandler` 自动调用）
- 消息队列（Kafka/RocketMQ 自动注入 TraceId）

### 手动创建 Span

```java
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.api.trace.Span;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

@Service
public class YourService {
    
    @Resource
    private Tracer tracer;
    
    public void doSomething() {
        Span span = tracer.spanBuilder("your-operation-name").startSpan();
        try (var scope = span.makeCurrent()) {
            // 你的业务逻辑
            span.setAttribute("custom.attribute", "value");
        } finally {
            span.end();
        }
    }
}
```

### 异步任务中的 Trace 传播

```java
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;

CompletableFuture.runAsync(() -> {
    // 在异步线程中恢复上下文
    try (Scope ignored = Context.current().makeCurrent()) {
        // 这里可以获取到父线程的 TraceId
        String traceId = TraceUtils.getTraceId();
    }
});
```

---

## 🔄 与 SkyWalking 的对比

| 功能 | SkyWalking APM | OpenTelemetry |
|------|---------------|---------------|
| TraceId 获取 | `TraceContext.traceId()` | `Span.fromContext().getTraceId()` |
| Agent 方式 | 必须 Java Agent | Starter 模式（无需 Agent） |
| 数据格式 | 私有协议 | OTLP (CNCF 标准) |
| 后端支持 | 仅 SkyWalking OAP | Jaeger, Zipkin, Tempo, Grafana 等 |
| 生态兼容性 | 主要国内使用 | 全球通用，云原生友好 |

---

## 🚀 迁移优势

1. **标准化**：OpenTelemetry 是 CNCF 孵化项目，行业标准
2. **厂商中立**：不绑定特定 APM 厂商
3. **多语言支持**：统一的 API 规范
4. **灵活的后端选择**：可以对接多种 Trace Backend
5. **更好的云原生支持**：Kubernetes、Service Mesh 友好

---

## 📝 日志集成

TraceId 会自动注入到 MDC 中，在 `logback-spring.xml` 中配置：

```xml
<appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
    <encoder>
        <pattern>%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] [%X{traceId}] %-5level %logger{36} - %msg%n</pattern>
    </encoder>
</appender>
```

---

## ⚠️ 注意事项

1. **性能影响**：开启链路追踪会有轻微的性能开销（通常 < 5%）
2. **采样率配置**：生产环境建议配置采样率，避免存储压力
3. **Endpoint 可达性**：确保应用能访问到 OTEL Collector 或 Trace Backend
4. **版本兼容性**：保持各 OpenTelemetry 组件版本一致（当前使用 1.32.0）

---

## 🔍 故障排查

### TraceId 为空

检查：
1. `opentelemetry.enabled=true` 是否配置
2. Endpoint 是否正确
3. Collector 是否正常运行

### 无法连接到 Collector

检查网络和防火墙规则，确保 4317 端口可达。

### 验证配置是否生效

```java
@Resource
private Tracer tracer;

// 打印 Tracer 信息
log.info("Tracer: {}", tracer);
```

---

## 📚 参考资料

- [OpenTelemetry 官方文档](https://opentelemetry.io/docs/)
- [Java SDK](https://opentelemetry.io/docs/instrumentation/java/)
- [OTLP Specification](https://opentelemetry.io/docs/specs/otlp/)
- [Jaeger Documentation](https://www.jaegertracing.io/docs/)
