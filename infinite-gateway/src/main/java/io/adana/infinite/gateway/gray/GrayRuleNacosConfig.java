package io.adana.infinite.gateway.gray;

import com.alibaba.nacos.api.NacosFactory;
import com.alibaba.nacos.api.config.ConfigService;
import com.alibaba.nacos.api.config.listener.Listener;
import com.alibaba.nacos.api.exception.NacosException;
import io.adana.infinite.framework.common.utils.json.JacksonUtil;
import jakarta.annotation.PostConstruct;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

/**
 * 灰度规则的 Nacos 监听装配
 *
 * <p>从 Nacos 配置中心加载 dataId=infinite.gray.dataId 的规则 JSON（数组）， 全量刷新到
 * GrayRuleRegistry；配置解析失败时保留旧规则（不清空），保证灰度中不会因误发布而失控。
 *
 * <p>结构参考 io.adana.infinite.gateway.config.DynamicRouteConfig。
 *
 * @author stanley
 */
@Slf4j
@Configuration
public class GrayRuleNacosConfig {

    private static final Executor LISTENER_EXECUTOR =
            Executors.newSingleThreadExecutor(
                    r -> {
                        Thread thread = new Thread(r, "nacos-gray-rule-listener");
                        thread.setDaemon(true);
                        return thread;
                    });

    private final GrayProperties grayProperties;
    private final GrayRuleRegistry grayRuleRegistry;

    private final String nacosServerAddr;
    private final String nacosNamespace;
    private final String nacosUsername;
    private final String nacosPassword;

    public GrayRuleNacosConfig(
            GrayProperties grayProperties,
            @Value("${spring.cloud.nacos.server-addr}") String nacosServerAddr,
            @Value("${spring.cloud.nacos.discovery.namespace}") String nacosNamespace,
            @Value("${spring.cloud.nacos.username}") String nacosUsername,
            @Value("${spring.cloud.nacos.password}") String nacosPassword) {
        this.grayProperties = grayProperties;
        this.grayRuleRegistry = grayRuleRegistry();
        this.nacosServerAddr = nacosServerAddr;
        this.nacosNamespace = nacosNamespace;
        this.nacosUsername = nacosUsername;
        this.nacosPassword = nacosPassword;
    }

    @Bean
    public GrayRuleRegistry grayRuleRegistry() {
        return new GrayRuleRegistry();
    }

    @Bean
    public GrayRouteResolver grayRouteResolver(GrayRuleRegistry registry) {
        return new GrayRouteResolver(registry);
    }

    @PostConstruct
    public void init() {
        if (!grayProperties.isEnabled()) {
            log.info("========== 灰度规则引擎未启用（infinite.gray.enabled=false） ==========");
            return;
        }
        log.info(
                "========== 灰度规则监听初始化开始 dataId={}, group={} ==========",
                grayProperties.getDataId(),
                grayProperties.getGroup());
        try {
            ConfigService configService = initConfigService();
            if (configService == null) {
                log.error("初始化 Nacos ConfigService 失败，灰度规则不可用，退回仅 header 驱动模式");
                return;
            }
            // 首次加载
            String json =
                    configService.getConfig(
                            grayProperties.getDataId(), grayProperties.getGroup(), 5000);
            applyRules(json);
            // 变更监听
            configService.addListener(
                    grayProperties.getDataId(),
                    grayProperties.getGroup(),
                    new Listener() {
                        @Override
                        public Executor getExecutor() {
                            return LISTENER_EXECUTOR;
                        }

                        @Override
                        public void receiveConfigInfo(String config) {
                            log.info("[GrayRule] 收到灰度规则变更，开始刷新");
                            applyRules(config);
                        }
                    });
            log.info("========== 灰度规则监听初始化成功 ==========");
        } catch (Exception e) {
            log.error("灰度规则监听初始化异常，退回仅 header 驱动模式", e);
        }
    }

    /** 解析并刷新规则；解析失败保留旧规则 */
    private void applyRules(String json) {
        if (!StringUtils.hasText(json)) {
            log.warn("[GrayRule] 规则内容为空，清空全部灰度规则");
            grayRuleRegistry.refresh(List.of());
            return;
        }
        try {
            List<GrayRule> rules = JacksonUtil.parseToList(json, GrayRule.class);
            int discarded = grayRuleRegistry.refresh(rules);
            log.info("[GrayRule] 规则刷新完成：生效 {} 条，丢弃 {} 条", grayRuleRegistry.all().size(), discarded);
        } catch (Exception e) {
            log.error("[GrayRule] 规则解析失败，保留旧规则", e);
        }
    }

    private ConfigService initConfigService() {
        try {
            Properties properties = new Properties();
            properties.put("serverAddr", nacosServerAddr);
            properties.put("namespace", nacosNamespace);
            properties.put("username", nacosUsername);
            properties.put("password", nacosPassword);
            return NacosFactory.createConfigService(properties);
        } catch (NacosException e) {
            log.error("Nacos ConfigService 初始化失败", e);
            return null;
        }
    }
}
