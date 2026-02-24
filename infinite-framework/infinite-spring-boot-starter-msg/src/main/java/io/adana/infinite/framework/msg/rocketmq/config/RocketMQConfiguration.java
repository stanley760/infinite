package io.adana.infinite.framework.msg.rocketmq.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.adana.infinite.framework.msg.rocketmq.template.RocketMQRestTemplate;
import jakarta.annotation.Resource;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.apache.rocketmq.spring.support.RocketMQMessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.env.Environment;
import org.springframework.messaging.converter.CompositeMessageConverter;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.converter.MessageConverter;

import java.util.List;

/**
 * @author stanley
 * @version v1.0
 * @description configure the type of LocalTime in java above 1.8
 * that cannot parse in rocketMQ
 * @date 2025/12/05 00:00
 **/
@ConditionalOnProperty("rocketmq.enabled")
@Configuration
@EnableConfigurationProperties(RocketMQProperties.class)
public class RocketMQConfiguration {

    @Resource
    private Environment environment;

    @Bean
    public RocketMQRestTemplate rocketMQRestTemplate(RocketMQTemplate rocketMQTemplate) {
        return new RocketMQRestTemplate(rocketMQTemplate);
    }

    @Bean
    @Primary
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

    @Bean
    @ConditionalOnProperty(name = "rocketmq.enhance.enabledIsolation", havingValue = "true")
    public EnvironmentIsolationConfig environmentSetup(RocketMQProperties properties) {
        return new EnvironmentIsolationConfig(properties, environment);
    }
}
