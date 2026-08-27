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
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JavaType;

/**
 * 灰度规则的 Nacos 监听装配
 *
 * <p>从 Nacos 配置中心加载 dataId=infinite.gray.dataId 的规则 JSON（数组）， 全量刷新到
 * GrayRuleRegistry；配置解析失败时保留旧规则（不清空），保证灰度中不会因误发布而失控。
 *
 * <p>结构参考 io.adana.infinite.gateway.config.DynamicRouteConfig。
 *
 * <p>装配方式：{@link #grayRuleRegistry()} 声明为 static @Bean，容器无需本配置类实例即可先行创建该
 * bean，再由构造器注入本类（@Configuration 构造器依赖自身静态 @Bean 是安全的）；严禁在构造器中 自调用 @Bean
 * 方法——ConfigurationClassEnhancer 拦截器在构造期尚未注入 beanFactory，会抛 IllegalStateException 导致网关启动失败。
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
            GrayRuleRegistry grayRuleRegistry,
            @Value("${spring.cloud.nacos.server-addr}") String nacosServerAddr,
            @Value("${spring.cloud.nacos.discovery.namespace}") String nacosNamespace,
            @Value("${spring.cloud.nacos.username}") String nacosUsername,
            @Value("${spring.cloud.nacos.password}") String nacosPassword) {
        this.grayProperties = grayProperties;
        this.grayRuleRegistry = grayRuleRegistry;
        this.nacosServerAddr = nacosServerAddr;
        this.nacosNamespace = nacosNamespace;
        this.nacosUsername = nacosUsername;
        this.nacosPassword = nacosPassword;
    }

    /** 静态 @Bean：不依赖本配置类实例即可创建，供构造器注入（见类 Javadoc 装配方式说明） */
    @Bean
    public static GrayRuleRegistry grayRuleRegistry() {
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
            List<GrayRule> rules = parseRules(json);
            int discarded = grayRuleRegistry.refresh(rules);
            log.info("[GrayRule] 规则刷新完成：生效 {} 条，丢弃 {} 条", grayRuleRegistry.all().size(), discarded);
        } catch (Exception e) {
            log.error("[GrayRule] 规则解析失败，保留旧规则", e);
        }
    }

    /**
     * 解析灰度规则 JSON（数组）为规则列表。
     *
     * <p>不使用 {@link JacksonUtil#parseToList(String, Class)}：其内部吞掉 DatabindException 返回空列表，会导致“合法
     * JSON 但形状错误”（对象非数组、weight 非数字等）的载荷被误当成 空规则集而清空全部灰度规则。本方法对任何解析/形状错误都直接抛出异常，由调用方保留旧规则。
     *
     * <p>项目使用 Jackson 3（tools.jackson），异常均为运行时异常，无受检 throws 声明。
     *
     * @param json 规则 JSON 文本
     * @return 解析出的规则列表
     * @throws JacksonException 语法错误或形状错误时抛出
     */
    static List<GrayRule> parseRules(String json) {
        JavaType type =
                JacksonUtil.OBJECT_MAPPER
                        .getTypeFactory()
                        .constructCollectionType(List.class, GrayRule.class);
        return JacksonUtil.OBJECT_MAPPER.readValue(json, type);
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
