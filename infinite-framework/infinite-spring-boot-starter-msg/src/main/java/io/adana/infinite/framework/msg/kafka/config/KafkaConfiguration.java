package io.adana.infinite.framework.msg.kafka.config;

import io.adana.infinite.framework.msg.kafka.aspect.KafkaProducerAspect;
import io.adana.infinite.framework.msg.kafka.core.DefaultKafkaOperations;
import io.adana.infinite.framework.msg.kafka.core.KafkaDestinationResolver;
import io.adana.infinite.framework.msg.kafka.core.KafkaOperations;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.util.StringUtils;

/**
 * Kafka configuration class
 *
 * @author stanley
 * @date 2026/06/02
 */
@AutoConfiguration(after = KafkaAutoConfiguration.class)
@ConditionalOnClass(KafkaTemplate.class)
@ConditionalOnProperty(prefix = "infinite.kafka", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(KafkaEnhanceProperties.class)
public class KafkaConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public KafkaDestinationResolver kafkaDestinationResolver(
            KafkaEnhanceProperties properties, Environment environment) {
        if (!StringUtils.hasText(properties.getEnvironment())) {
            String[] activeProfiles = environment.getActiveProfiles();
            if (activeProfiles.length > 0) {
                properties.setEnvironment(activeProfiles[0]);
            }
        }
        return new KafkaDestinationResolver(properties);
    }

    @Bean
    @ConditionalOnBean(KafkaTemplate.class)
    @ConditionalOnMissingBean
    public KafkaOperations kafkaOperations(
            KafkaTemplate<String, Object> kafkaTemplate,
            KafkaDestinationResolver destinationResolver) {
        return new DefaultKafkaOperations(kafkaTemplate, destinationResolver);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(
            prefix = "infinite.kafka.enhance",
            name = "annotation-enabled",
            havingValue = "true",
            matchIfMissing = true)
    public KafkaProducerAspect kafkaProducerAspect(KafkaOperations kafkaOperations) {
        return new KafkaProducerAspect(kafkaOperations);
    }

    /**
     * Kafka 消费者监听器后置处理器
     *
     * <p>当启用环境隔离时，自动为 @KafkaListener 注解的 topics 和 groupId 添加环境后缀。
     *
     * <p>注入 {@link ObjectProvider} 而非直接依赖：BeanPostProcessor 在容器早期创建，直接依赖会把
     * KafkaDestinationResolver（进而 KafkaConfiguration、KafkaEnhanceProperties）提前实例化。
     */
    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(
            prefix = "infinite.kafka.enhance",
            name = "enabled-isolation",
            havingValue = "true")
    public static KafkaListenerBeanPostProcessor kafkaListenerBeanPostProcessor(
            ObjectProvider<KafkaDestinationResolver> destinationResolver) {
        return new KafkaListenerBeanPostProcessor(destinationResolver);
    }
}
