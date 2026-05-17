package io.adana.infinite.framework.msg.kafka.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.adana.infinite.framework.msg.kafka.aspect.KafkaProducerAspect;
import io.adana.infinite.framework.msg.kafka.core.DefaultKafkaOperations;
import io.adana.infinite.framework.msg.kafka.core.KafkaDestinationResolver;
import io.adana.infinite.framework.msg.kafka.core.KafkaOperations;
import io.adana.infinite.framework.msg.kafka.registry.DefaultKafkaConsumerRegistry;
import io.adana.infinite.framework.msg.kafka.registry.KafkaConsumerBeanPostProcessor;
import io.adana.infinite.framework.msg.kafka.registry.KafkaConsumerRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.util.StringUtils;

@AutoConfiguration(after = KafkaAutoConfiguration.class)
@ConditionalOnClass(KafkaTemplate.class)
@ConditionalOnProperty(prefix = "kafka", name = "enabled", havingValue = "true", matchIfMissing = false)
@EnableConfigurationProperties(KafkaEnhanceProperties.class)
public class KafkaConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public KafkaDestinationResolver kafkaDestinationResolver(KafkaEnhanceProperties properties,
                                                             Environment environment) {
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
    public KafkaOperations kafkaOperations(KafkaTemplate<String, Object> kafkaTemplate,
                                           KafkaDestinationResolver destinationResolver) {
        return new DefaultKafkaOperations(kafkaTemplate, destinationResolver);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "kafka.enhance", name = "annotation-enabled", havingValue = "true", matchIfMissing = true)
    public KafkaProducerAspect kafkaProducerAspect(KafkaOperations kafkaOperations) {
        return new KafkaProducerAspect(kafkaOperations);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "kafka.enhance.consumer", name = "enabled", havingValue = "true")
    public KafkaConsumerRegistry kafkaConsumerRegistry(KafkaDestinationResolver destinationResolver,
                                                       KafkaEnhanceProperties enhanceProperties,
                                                       KafkaProperties kafkaProperties,
                                                       ObjectProvider<ObjectMapper> objectMapper,
                                                       ObjectProvider<ConsumerFactory<String, Object>> consumerFactory) {
        return new DefaultKafkaConsumerRegistry(destinationResolver, enhanceProperties, kafkaProperties, objectMapper, consumerFactory);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "kafka.enhance.consumer", name = "enabled", havingValue = "true")
    public KafkaConsumerBeanPostProcessor kafkaConsumerBeanPostProcessor(KafkaConsumerRegistry registry) {
        return new KafkaConsumerBeanPostProcessor(registry);
    }

    @Bean
    @ConditionalOnMissingBean
    public ObjectMapper kafkaObjectMapper() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        return objectMapper;
    }
}
