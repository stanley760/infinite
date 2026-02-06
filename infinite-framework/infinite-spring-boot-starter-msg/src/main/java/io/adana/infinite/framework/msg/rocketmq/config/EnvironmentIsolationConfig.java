package io.adana.infinite.framework.msg.rocketmq.config;

import io.adana.infinite.framework.common.exception.CommonBizException;
import io.adana.infinite.framework.common.exception.ServerException;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.support.DefaultRocketMQListenerContainer;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;

/**
 * RocketMQ 环境隔离配置
 * <p>
 * 自动从 Spring 的 Environment 中获取当前激活的环境（spring.profiles.active），
 * 并在 topic 和 consumerGroup 后添加环境后缀，实现环境隔离。
 * </p>
 * <p>
 * 优先级：
 * 1. 配置文件中的 rocketmq.enhance.environment（显式配置，优先级最高）
 * 2. spring.profiles.active（自动获取）
 * 3. 默认值 "prod"（兜底）
 * </p>
 *
 * @author stanley
 * @version v1.0
 * @since 1.0.0
 **/
@Slf4j
public class EnvironmentIsolationConfig implements BeanPostProcessor {

    private final RocketMQProperties properties;
    private final Environment springEnvironment;

    public EnvironmentIsolationConfig(RocketMQProperties properties, Environment springEnvironment) {
        this.properties = properties;
        this.springEnvironment = springEnvironment;
    }

    /**
     * 获取实际的环境名称
     * <p>
     * 优先级：
     * 1. 配置文件中的 rocketmq.enhance.environment
     * 2. spring.profiles.active
     * 3. 默认值 "prod"
     * </p>
     *
     * @return 环境名称
     */
    private String getEffectiveEnvironment() {
        // 1. 优先使用配置文件中的显式配置
        if (StringUtils.hasText(properties.getEnvironment())) {
            String env = properties.getEnvironment().trim();
            log.debug("使用配置文件中的环境: {}", env);
            return env;
        }

        // 2. 从 spring.profiles.active 获取
        String[] activeProfiles = springEnvironment.getActiveProfiles();
        if (activeProfiles.length > 0) {
            // 使用第一个激活的 profile
            String env = activeProfiles[0];
            log.debug("从 spring.profiles.active 获取环境: {}", env);
            return env;
        }

        // 3. 兜底：尝试从 spring.profiles.default 获取
        String[] defaultProfiles = springEnvironment.getDefaultProfiles();
        if (defaultProfiles.length > 0) {
            String env = defaultProfiles[0];
            log.debug("从 spring.profiles.default 获取环境: {}", env);
            return env;
        }

        throw new ServerException(CommonBizException.CONFIG_ERROR.getMsg(), CommonBizException.CONFIG_ERROR.getCode());
    }

    /**
     * 在装载Bean之前实现参数修改
     * <p>
     * 如果启用了环境隔离，自动在 topic 和 consumerGroup 后添加环境后缀
     * </p>
     */
    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) throws BeansException {
        if (bean instanceof DefaultRocketMQListenerContainer container) {
            if (properties.isEnabledIsolation()) {
                String environment = getEffectiveEnvironment();

                if (StringUtils.hasText(environment)) {
                    String originalTopic = container.getTopic();
                    String originalConsumerGroup = container.getConsumerGroup();

                    String newTopic = String.join("_", originalTopic, environment);
                    String newConsumerGroup = String.join("_", originalConsumerGroup, environment);

                    container.setTopic(newTopic);
                    container.setConsumerGroup(newConsumerGroup);

                    log.info("环境隔离已启用: topic {} -> {}, consumerGroup {} -> {}",
                            originalTopic, newTopic, originalConsumerGroup, newConsumerGroup);
                }
            }
            return container;
        }
        return bean;
    }
}
