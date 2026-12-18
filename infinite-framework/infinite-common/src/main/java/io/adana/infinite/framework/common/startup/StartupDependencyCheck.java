package io.adana.infinite.framework.common.startup;

import com.nimbusds.jose.jwk.JWKSet;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationPreparedEvent;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.Environment;

/**
 * 启动依赖检查：应用声明过的依赖不可达时，控制台输出缺了哪些并阻塞启动。
 *
 * <p>触发时机为 {@link ApplicationPreparedEvent}：Environment 已就绪（{@code spring.config.import} 含 {@code
 * optional:nacos:} 已全部处理完），但容器尚未 refresh——因此不会创建 Bean、不绑定端口、不导出 Dubbo 服务、不向 Nacos
 * 注册，缺依赖的进程绝不带着半份配置对外提供服务。探测在事件回调（主启动线程）上同步执行，失败即抛 {@link IllegalStateException}，由 {@code
 * SpringApplication.run} 关上下文后让进程以非零码退出。
 *
 * <p>依赖清单完全由 {@link Environment} 推导：属性缺失或为空、或框架自身的开关没打开，都说明本应用没用到该依赖，直接跳过（绝不硬编码期望清单）。
 *
 * <ul>
 *   <li>{@code infinite.security.jwt.jwks-uri} → infinite-system 的 JWKS 端点：HTTP 探测，且校验响应体是含公钥的有效
 *       JWKS——仅 HTTP 200 不算可达，实测过租户过滤器把 JWKS 拦成 200 + 包装错误 JSON
 *   <li>{@code spring.cloud.nacos.server-addr}（为空时退到 {@code spring.cloud.nacos.config.} / {@code
 *       spring.cloud.nacos.discovery.} 的同名键）→ Nacos：TCP 探测，多地址任一连通即可
 *   <li>{@code spring.data.redis.host}/{@code port} → Redis：TCP 探测
 *   <li>{@code spring.kafka.bootstrap-servers} 且 {@code infinite.kafka.enabled=true}（与
 *       KafkaConfiguration 的开关一致，默认关）→ Kafka：TCP 探测，多地址任一连通即可
 *   <li>{@code infinite.etcd.endpoints} 且 {@code infinite.etcd.enable=true}（与
 *       EtcdGlobalConfiguration 的开关一致，默认关）→ etcd：TCP 探测，多地址同上
 *   <li>{@code spring.cloud.sentinel.transport.dashboard} → Sentinel 控制台：TCP
 *       探测；它只是可选控制平面，且由共享配置发给每个应用， 不可达时单独告警，<b>不阻塞启动</b>
 * </ul>
 *
 * <p>开关与超时：{@code infinite.startup.check.enabled=false} 整体关闭本检查（逃生开关，探测不再发生、无任何输出）， {@code
 * infinite.startup.check.connect-timeout} 为单个地址的连接超时（默认 2s，非正值一律按默认值处理，否则连接会无限等待或报错，最坏延迟约 依赖数×该值）。
 * 属性经 {@link Binder} 读取，支持 yml、{@code -D}、环境变量与 Nacos 下发。
 *
 * <p>已知限制：
 *
 * <ul>
 *   <li>Redis/etcd 的地址通常由 Nacos 下发，Nacos 不可达时这些属性读不到、不会被枚举；Nacos 自身失败必然阻塞启动，并在清单里注明这一行提示。
 *   <li>Nacos 只做 8848 端口的 TCP 连通性探测：端口开着但服务端拒答（鉴权失败、命名空间不存在、配置接口异常）探不出来， 这与 nacos-client
 *       自身的失败表现一致，不在本检查里重复判定。
 *   <li>刻意不探测 MySQL（{@code spring.datasource.url} 是 ENC(...) 密文，且数据源绑定本身会让启动大声失败）与 check=false 的
 *       Dubbo provider（无可推导的地址属性）。
 *   <li>{@code jwks-uri} 不得指向本应用自己的端口，否则会自探自、启动即被自己阻塞。
 *   <li>{@code @SpringBootTest} 启动的上下文自动跳过，测试不受本检查影响。
 * </ul>
 *
 * @author stanley
 */
public class StartupDependencyCheck implements ApplicationListener<ApplicationPreparedEvent> {

    private static final Logger log = LoggerFactory.getLogger(StartupDependencyCheck.class);

    private static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(2);

    private static final String MARKER = "[startup-check]";

    private static final String TEST_CONTEXT_LOADER_LISTENER =
            "org.springframework.boot.test.context.SpringBootContextLoader$PrepareEnvironmentListener";

    @Override
    public void onApplicationEvent(ApplicationPreparedEvent event) {
        if (isTestRun(event)) {
            return;
        }
        Environment env = event.getApplicationContext().getEnvironment();
        Binder binder = Binder.get(env);
        if (!binder.bind("infinite.startup.check.enabled", Boolean.class).orElse(true)) {
            return;
        }
        Duration timeout =
                binder.bind("infinite.startup.check.connect-timeout", Duration.class)
                        .orElse(DEFAULT_CONNECT_TIMEOUT);
        if (timeout.isZero() || timeout.isNegative()) {
            // 0/负值在 Socket.connect 里是"永不超时"、在 HttpRequest 里是非法参数，都会取代"打印缺失再阻塞"
            timeout = DEFAULT_CONNECT_TIMEOUT;
        }
        List<Dependency> deps = buildDependencies(env);
        if (deps.isEmpty()) {
            log.debug("{} 未声明可探测的依赖，跳过检查", MARKER);
            return;
        }
        List<String> failures = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        boolean nacosFailed = false;
        for (Dependency dep : deps) {
            String reason = probe(dep, timeout);
            if (reason == null) {
                continue;
            }
            if (!dep.blocking()) {
                log.warn("{} {} {} -> {}（可选依赖，不阻塞启动）", MARKER, dep.name(), dep.address(), reason);
                continue;
            }
            failures.add("  - " + dep.name() + " " + dep.address() + " -> " + reason);
            missing.add(dep.name() + "<" + dep.address() + ">");
            nacosFailed |= dep.nacos();
        }
        if (failures.isEmpty()) {
            log.debug("{} {} 个依赖全部可达", MARKER, deps.size());
            return;
        }
        // Nacos 还下发其他依赖的地址：它不可达时清单可能不完整，必须显式注明（措辞只能是"未列入本清单"）
        String msg =
                MARKER
                        + " 应用 "
                        + safeProp(env, "spring.application.name", "unknown")
                        + " 启动被阻塞：以下 "
                        + failures.size()
                        + "/"
                        + deps.size()
                        + " 个已声明依赖不可达\n"
                        + String.join("\n", failures)
                        + (nacosFailed ? "\n  注意: Nacos 不可达，仅由 Nacos 下发且本地未声明地址的依赖未列入本清单" : "");
        log.error(msg);
        throw new IllegalStateException(
                MARKER + " 启动被阻塞，缺失依赖: " + String.join(", ", missing).replace('\n', ' '));
    }

    /** {@code @SpringBootTest} 的上下文由 SpringBootContextLoader 注册自己的监听器，据此跳过，不改变测试行为 */
    private static boolean isTestRun(ApplicationPreparedEvent event) {
        return event.getSpringApplication().getListeners().stream()
                .anyMatch(
                        listener ->
                                TEST_CONTEXT_LOADER_LISTENER.equals(listener.getClass().getName()));
    }

    /**
     * 容错读属性：Environment.getProperty 对含无法解析 ${} 占位符的值会抛 PlaceholderResolutionException（Boot 的 Binder
     * 宽松、Environment 严格），单个坏属性只跳过对应依赖，不因属性读取错误而误判为缺失。
     */
    private static String safeProp(Environment env, String key, String defaultValue) {
        try {
            return env.getProperty(key, defaultValue);
        } catch (Exception e) {
            log.warn("{} 读取属性 {} 失败，跳过对应依赖: {}", MARKER, key, e.toString());
            return defaultValue;
        }
    }

    private static String safeProp(Environment env, String key) {
        return safeProp(env, key, null);
    }

    /** 按顺序取第一个非空属性值（Nacos 地址存在顶层与 config./discovery. 三种写法） */
    private static String firstProp(Environment env, String... keys) {
        for (String key : keys) {
            String value = safeProp(env, key);
            if (StringUtils.isNotBlank(value)) {
                return value;
            }
        }
        return null;
    }

    /**
     * 框架自身的开关是否打开：缺省即 false，与 {@code @ConditionalOnProperty(havingValue = "true")} 且不写
     * matchIfMissing 的写法一致——没启用的客户端不算本应用的依赖。
     */
    private static boolean enabled(Environment env, String key) {
        return Boolean.parseBoolean(safeProp(env, key, "false"));
    }

    /** 从 Environment 推导依赖清单；属性缺失或开关没开说明本应用没用到该依赖，直接跳过 */
    private static List<Dependency> buildDependencies(Environment env) {
        List<Dependency> deps = new ArrayList<>();
        String jwksUri = safeProp(env, "infinite.security.jwt.jwks-uri");
        if (StringUtils.isNotBlank(jwksUri)) {
            deps.add(new Dependency("infinite-system（JWKS 公钥端点）", jwksUri, true, 0, false, true));
        }
        String nacos =
                firstProp(
                        env,
                        "spring.cloud.nacos.server-addr",
                        "spring.cloud.nacos.config.server-addr",
                        "spring.cloud.nacos.discovery.server-addr");
        if (StringUtils.isNotBlank(nacos)) {
            deps.add(new Dependency("Nacos（配置/注册中心）", nacos, false, 8848, true, true));
        }
        String redisHost = safeProp(env, "spring.data.redis.host");
        if (StringUtils.isNotBlank(redisHost)) {
            String redisAddr = redisHost + ":" + safeProp(env, "spring.data.redis.port", "6379");
            deps.add(new Dependency("Redis", redisAddr, false, 6379, false, true));
        }
        String kafka = safeProp(env, "spring.kafka.bootstrap-servers");
        if (StringUtils.isNotBlank(kafka) && enabled(env, "infinite.kafka.enabled")) {
            deps.add(new Dependency("Kafka", kafka, false, 9092, false, true));
        }
        String etcd = safeProp(env, "infinite.etcd.endpoints");
        if (StringUtils.isNotBlank(etcd) && enabled(env, "infinite.etcd.enable")) {
            deps.add(new Dependency("etcd（雪花 ID 协调器）", etcd, false, 2379, false, true));
        }
        String sentinel = safeProp(env, "spring.cloud.sentinel.transport.dashboard");
        if (StringUtils.isNotBlank(sentinel)) {
            deps.add(
                    new Dependency(
                            "Sentinel Dashboard（限流控制台）", sentinel, false, 8080, false, false));
        }
        return deps;
    }

    /**
     * 单个依赖探测，可达返回 null，不可达返回原因（该原因即阻塞启动的理由）。 HTTP 依赖要求 200 且响应体是含公钥的有效 JWKS； TCP
     * 依赖对逗号分隔的多地址逐个探测、任一连通即通过。
     */
    private static String probe(Dependency dep, Duration timeout) {
        if (dep.http()) {
            try {
                HttpClient client = HttpClient.newBuilder().connectTimeout(timeout).build();
                HttpRequest request =
                        HttpRequest.newBuilder(URI.create(dep.address()))
                                .timeout(timeout.multipliedBy(2))
                                .GET()
                                .build();
                HttpResponse<String> response =
                        client.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 200) {
                    return "端点返回 HTTP " + response.statusCode();
                }
                // 仅 200 不算可达：必须与消费方 JWKSet.parse 用同一标准验收响应体
                try {
                    if (JWKSet.parse(response.body()).getKeys().isEmpty()) {
                        return "JWKS 响应不含任何公钥";
                    }
                } catch (Exception e) {
                    return "响应不是有效 JWKS（" + e + "）";
                }
                return null;
            } catch (InterruptedException e) {
                // fail-fast：探测被打断时宁可阻塞启动，也不放行一个没验过的依赖
                Thread.currentThread().interrupt();
                return e.toString();
            } catch (Exception e) {
                return e.toString();
            }
        }
        // 多地址逐个探测、任一连通即通过——与 Kafka/Nacos/etcd 客户端的故障转移语义一致；
        // 全部失败才逐地址列出异常，避免把某个节点的失败归到整个集群
        String[] addresses = StringUtils.split(dep.address(), ',');
        StringJoiner failures = new StringJoiner("；");
        boolean anyParsed = false;
        for (String raw : addresses) {
            String addr = raw.trim();
            if (addr.isEmpty()) {
                continue;
            }
            HostPort hp = parseHostPort(addr, dep.defaultPort());
            if (hp == null) {
                failures.add(addr + " → 无法解析地址");
                continue;
            }
            anyParsed = true;
            try (Socket socket = new Socket()) {
                socket.connect(
                        new InetSocketAddress(hp.host(), hp.port()), (int) timeout.toMillis());
                return null;
            } catch (Exception e) {
                failures.add(addr + " → " + e);
            }
        }
        if (!anyParsed) {
            return "无法解析地址: " + dep.address();
        }
        return failures.toString();
    }

    /** 解析 host:port（允许 http(s):// 前缀与缺省端口）；解析失败返回 null */
    private static HostPort parseHostPort(String address, int defaultPort) {
        String s = address;
        if (s.startsWith("http://")) {
            s = s.substring("http://".length());
        } else if (s.startsWith("https://")) {
            s = s.substring("https://".length());
        }
        // 去掉路径部分（etcd endpoints 可能带 /path）
        s = StringUtils.substringBefore(s, "/");
        int idx = s.lastIndexOf(':');
        if (idx < 0) {
            return s.isEmpty() ? null : new HostPort(s, defaultPort);
        }
        String host = s.substring(0, idx);
        String portStr = s.substring(idx + 1);
        if (host.isEmpty() || portStr.isEmpty()) {
            return null;
        }
        try {
            int port = Integer.parseInt(portStr);
            if (port <= 0 || port > 65535) {
                return null;
            }
            return new HostPort(host, port);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 依赖描述：name=控制台里的名字；http=true 走 HTTP 探测；defaultPort 仅 TCP 探测用； nacos=true
     * 标记该依赖还下发其他依赖的地址（Nacos），缺失时清单需注明可能不完整； blocking=false 表示不可达只告警、不参与阻塞（Sentinel 控制台）
     */
    private record Dependency(
            String name,
            String address,
            boolean http,
            int defaultPort,
            boolean nacos,
            boolean blocking) {}

    private record HostPort(String host, int port) {}
}
