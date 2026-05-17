package io.adana.infinite.framework.msg.rocketmq.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.adana.infinite.framework.msg.rocketmq.aspect.RocketMQProducerAspect;
import io.adana.infinite.framework.msg.rocketmq.core.DefaultRocketMQOperations;
import io.adana.infinite.framework.msg.rocketmq.core.RocketMQLocalTransactionExecutor;
import io.adana.infinite.framework.msg.rocketmq.core.RocketMQDestinationResolver;
import io.adana.infinite.framework.msg.rocketmq.core.RocketMQOperations;
import io.adana.infinite.framework.msg.rocketmq.core.RocketMQTransactionListenerAdapter;
import io.adana.infinite.framework.msg.rocketmq.registry.DefaultRocketMQConsumerRegistry;
import io.adana.infinite.framework.msg.rocketmq.registry.RocketMQConsumerBeanPostProcessor;
import io.adana.infinite.framework.msg.rocketmq.registry.RocketMQConsumerRegistry;
import jakarta.annotation.Resource;
import org.apache.rocketmq.client.producer.TransactionMQProducer;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.apache.rocketmq.spring.support.RocketMQMessageConverter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.core.env.Environment;
import org.springframework.messaging.converter.CompositeMessageConverter;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.converter.MessageConverter;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * @author stanley
 * @version v1.0
 * @description configure the type of LocalTime in java above 1.8
 * that cannot parse in rocketMQ
 * @date 2025/12/05 00:00
 **/
@AutoConfiguration(afterName = "org.apache.rocketmq.spring.autoconfigure.RocketMQAutoConfiguration")
@ConditionalOnClass(name = "org.apache.rocketmq.spring.core.RocketMQTemplate")
@ConditionalOnProperty(prefix = "rocketmq", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(RocketMQProperties.class)
public class RocketMQConfiguration {

    @Resource
    private Environment environment;

    @Bean
    @ConditionalOnMissingBean
    public RocketMQDestinationResolver rocketMQDestinationResolver(RocketMQProperties properties) {
        if (!StringUtils.hasText(properties.getEnvironment())) {
            String[] activeProfiles = environment.getActiveProfiles();
            if (activeProfiles.length > 0) {
                properties.setEnvironment(activeProfiles[0]);
            }
        }
        return new RocketMQDestinationResolver(properties);
    }

    @Bean
    @ConditionalOnMissingBean
    public RocketMQOperations rocketMQOperations(RocketMQTemplate rocketMQTemplate,
                                                 RocketMQDestinationResolver destinationResolver) {
        return new DefaultRocketMQOperations(rocketMQTemplate, destinationResolver);
    }

    @Bean
    @ConditionalOnMissingBean
    public RocketMQTransactionListenerAdapter rocketMQTransactionListenerAdapter(
            RocketMQTemplate rocketMQTemplate,
            ObjectProvider<RocketMQLocalTransactionExecutor> executorsProvider) {
        List<RocketMQLocalTransactionExecutor> executors = executorsProvider.stream().toList();
        RocketMQTransactionListenerAdapter adapter = new RocketMQTransactionListenerAdapter(executors);
        if (rocketMQTemplate.getProducer() instanceof TransactionMQProducer transactionMQProducer) {
            transactionMQProducer.setTransactionListener(adapter);
        }
        return adapter;
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "rocketmq.enhance", name = "annotation-enabled", havingValue = "true", matchIfMissing = true)
    public RocketMQProducerAspect rocketMQProducerAspect(RocketMQOperations rocketMQOperations) {
        return new RocketMQProducerAspect(rocketMQOperations);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "rocketmq.enhance.consumer", name = "enabled", havingValue = "true")
    public RocketMQConsumerRegistry rocketMQConsumerRegistry(RocketMQDestinationResolver destinationResolver,
                                                             Environment environment,
                                                             ObjectProvider<ObjectMapper> objectMapper) {
        return new DefaultRocketMQConsumerRegistry(destinationResolver, environment, objectMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "rocketmq.enhance.consumer", name = "enabled", havingValue = "true")
    public RocketMQConsumerBeanPostProcessor rocketMQConsumerBeanPostProcessor(RocketMQConsumerRegistry registry) {
        return new RocketMQConsumerBeanPostProcessor(registry);
    }

    @Bean
    @Primary
    @ConditionalOnMissingBean(RocketMQMessageConverter.class)
    public RocketMQMessageConverter rocketMQMessageConverter() {
        RocketMQMessageConverter converter = new RocketMQMessageConverter();
        CompositeMessageConverter compositeMessageConverter = (CompositeMessageConverter) converter.getMessageConverter();
        List<MessageConverter> messageConverterList = compositeMessageConverter.getConverters();
        for (MessageConverter messageConverter : messageConverterList) {
            if (messageConverter instanceof MappingJackson2MessageConverter jackson2MessageConverter) {
                ObjectMapper objectMapper = jackson2MessageConverter.getObjectMapper();
                objectMapper.registerModules(new JavaTimeModule());
            }
        }
        return converter;
    }

}
