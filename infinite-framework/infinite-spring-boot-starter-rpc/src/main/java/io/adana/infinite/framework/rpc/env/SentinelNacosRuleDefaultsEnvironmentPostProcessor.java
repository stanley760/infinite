package io.adana.infinite.framework.rpc.env;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.PropertySource;

/**
 * Sentinel Nacos 规则数据源约定装配
 *
 * <p>将 {@code spring.cloud.sentinel.datasource.*} 样板配置收敛到 rpc starter： 按 {@code
 * ${spring.application.name}-flow-rules} / {@code ${spring.application.name}-degrade-rules}（groupId
 * {@code SENTINEL_GROUP}）约定， 自动为 flow + degrade 两类规则注册 Nacos 数据源。业务服务仅需在 Nacos 配置对应规则 JSON， 无需在本地
 * yml 重复数据源样板。
 *
 * <p>装配规则（显式配置永远优先）：
 *
 * <ul>
 *   <li>{@code infinite.rpc.sentinel.enabled=false}（如 Provider 侧的 infrabase）→ 整体跳过
 *   <li>{@code infinite.rpc.sentinel.datasource-enabled=false} → 仅跳过数据源装配（保留 Dubbo Filter）
 *   <li>用户已为某 rule-type 显式配置数据源 → 该类型跳过（避免同 rule-type 双数据源导致 register2Property 相互覆盖）
 *   <li>属性源 {@code addLast}（最低优先级）：任何精确 key 的显式配置均可覆盖约定值
 * </ul>
 *
 * <p>执行时机：{@link Ordered#LOWEST_PRECEDENCE}，晚于 {@code ConfigDataEnvironmentPostProcessor} （ORDER =
 * MIN_VALUE + 10）， 因此能读到本地 application-*.yml 与 {@code spring.config.import} 引入的 per-app Nacos 配置；
 * 共享/扩展配置（infinite-microservice.yml 等）由 registercenter 在 env-prepared 之后注入，晚于本处理器—— 数据源 dataId 为
 * per-app 约定，语义上不属于共享配置，此盲区可接受（精确 key 冲突仍由 addLast 优先级兜底）。
 *
 * <p>约束：数据源的真正创建由 spring-cloud-starter-alibaba-sentinel 的 SentinelDataSourceHandler 完成，
 * 本处理器只注入约定属性（值为占位符，绑定时解析）； 未引入该依赖时属性静默忽略，无副作用。
 *
 * @author stanley
 */
public class SentinelNacosRuleDefaultsEnvironmentPostProcessor
        implements EnvironmentPostProcessor, Ordered {

    /** 约定属性注入的 PropertySource 名称 */
    static final String PROPERTY_SOURCE_NAME = "infiniteRpcSentinelRuleDefaults";

    private static final String KEY_SENTINEL_ENABLED = "infinite.rpc.sentinel.enabled";
    private static final String KEY_DATASOURCE_ENABLED = "infinite.rpc.sentinel.datasource-enabled";

    /** spring.cloud.sentinel.datasource 前缀（SCA SentinelDataSourceHandler 消费） */
    private static final String DATASOURCE_PREFIX = "spring.cloud.sentinel.datasource.";

    /** rule-type 属性后缀，用于探测用户已配置的数据源规则类型 */
    private static final String RULE_TYPE_SUFFIX = ".rule-type";

    /** 默认装配的规则类型（与 Nacos dataId 后缀约定一致） */
    private static final String[] DEFAULT_RULE_TYPES = {"flow", "degrade"};

    /** 规则存放分组（与定制版 Sentinel Dashboard 推送约定一致） */
    private static final String GROUP_ID = "SENTINEL_GROUP";

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }

    @Override
    public void postProcessEnvironment(
            ConfigurableEnvironment environment, SpringApplication application) {
        if (environment.getPropertySources().contains(PROPERTY_SOURCE_NAME)) {
            return;
        }
        if (!environment.getProperty(KEY_SENTINEL_ENABLED, Boolean.class, true)) {
            return;
        }
        if (!environment.getProperty(KEY_DATASOURCE_ENABLED, Boolean.class, true)) {
            return;
        }
        // Nacos 地址未配置（非 Nacos 注册体系）时无法定位数据源，跳过
        if (!environment.containsProperty("spring.cloud.nacos.server-addr")) {
            return;
        }

        Set<String> userRuleTypes = findUserConfiguredRuleTypes(environment);

        Map<String, Object> defaults = new HashMap<>();
        for (String ruleType : DEFAULT_RULE_TYPES) {
            if (userRuleTypes.contains(ruleType)) {
                continue;
            }
            putDatasourceConvention(defaults, ruleType);
        }
        if (defaults.isEmpty()) {
            return;
        }
        environment
                .getPropertySources()
                .addLast(new MapPropertySource(PROPERTY_SOURCE_NAME, defaults));
    }

    /**
     * 生成某规则类型的 Nacos 数据源约定属性
     *
     * <p>值为占位符，延迟到 SCA SentinelDataSourceHandler 绑定时解析（此时全部属性源已就绪）。 命名空间沿用既有本地配置惯例 {@code
     * ${spring.cloud.nacos.discovery.namespace:dev}}。
     */
    private void putDatasourceConvention(Map<String, Object> defaults, String ruleType) {
        String prefix = DATASOURCE_PREFIX + ruleType + ".nacos.";
        defaults.put(prefix + "server-addr", "${spring.cloud.nacos.server-addr}");
        defaults.put(prefix + "namespace", "${spring.cloud.nacos.discovery.namespace:dev}");
        defaults.put(prefix + "dataId", "${spring.application.name}-" + ruleType + "-rules");
        defaults.put(prefix + "groupId", GROUP_ID);
        defaults.put(prefix + "data-type", "json");
        defaults.put(prefix + "rule-type", ruleType);
    }

    /**
     * 扫描全部可枚举属性源，收集用户已显式配置数据源的 rule-type 集合
     *
     * <p>SCA 数据源名为任意标识（{@code datasource.<名称>.<类型>.rule-type}）， 同 rule-type 重复注册数据源会经
     * register2Property 相互覆盖， 因此按 rule-type（而非数据源名）判定是否让位。
     */
    private Set<String> findUserConfiguredRuleTypes(ConfigurableEnvironment environment) {
        Set<String> ruleTypes = new HashSet<>();
        for (PropertySource<?> source : environment.getPropertySources()) {
            if (!(source instanceof EnumerablePropertySource<?> enumerable)) {
                continue;
            }
            for (String name : enumerable.getPropertyNames()) {
                if (name.startsWith(DATASOURCE_PREFIX) && name.endsWith(RULE_TYPE_SUFFIX)) {
                    Object value = enumerable.getProperty(name);
                    if (value != null) {
                        ruleTypes.add(String.valueOf(value));
                    }
                }
            }
        }
        return ruleTypes;
    }
}
