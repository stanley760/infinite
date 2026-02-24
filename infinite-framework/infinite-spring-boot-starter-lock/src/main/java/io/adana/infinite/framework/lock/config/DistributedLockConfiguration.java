package io.adana.infinite.framework.lock.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.adana.infinite.framework.etcd.domain.EtcdProperties;
import io.adana.infinite.framework.lock.builder.DefaultDistributedLockKeyBuilder;
import io.adana.infinite.framework.lock.domain.DistributedLockProperties;
import io.adana.infinite.framework.lock.factory.DistributedLockFactory;
import io.adana.infinite.framework.lock.service.DistributedLockService;
import io.adana.infinite.framework.zookeeper.domain.ZookeeperProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.boot.autoconfigure.AutoConfigureOrder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.core.Ordered;
import org.springframework.core.convert.support.GenericConversionService;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializer;

import java.util.List;

/**
 * @author sakura
 * @description:
 * @datetime 2023-03-14 14:47
 * @version: 1.0
 */
@AutoConfigureOrder(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
@ComponentScan(basePackages = {"io.adana.infinite.common.lock.*"})
@EnableConfigurationProperties(value = {DistributedLockProperties.class, ZookeeperProperties.class, EtcdProperties.class})
public class DistributedLockConfiguration {

    private final DistributedLockProperties lockProperties;

    /**
     * 注册自定义转换器，使 lockService 属性支持字符串到类类型的转换
     *
     * @param conversionService Spring 的转换服务
     * @return 转换服务
     */
    @Bean
    public DistributedLockServiceConverter distributedLockServiceConverter(
            GenericConversionService conversionService) {
        DistributedLockServiceConverter converter = new DistributedLockServiceConverter();
        conversionService.addConverter(converter);
        return converter;
    }

    /**
     * defined a bean with the name is distributedLockFactory to spring container.
     *
     * @param services related with different implementations.
     * @return {@link DistributedLockFactory}
     */
    @Bean("distributedLockFactory")
    @ConditionalOnMissingBean
    public DistributedLockFactory distributedLockFactory(List<DistributedLockService<?>> services) {
        DistributedLockFactory factory = new DistributedLockFactory();
        factory.setLockProperties(lockProperties);
        // transfer the parameter thought invoking the method
        factory.setLockServices(services);
        return factory;
    }


    /**
     * defined a bean with a parser from which are some annotation's properties.
     *
     * @param beanFactory {@link BeanFactory}
     * @return {@link DefaultDistributedLockKeyBuilder}
     */
    @Bean("defaultDistributedLockKeyBuilder")
    @ConditionalOnMissingBean
    public DefaultDistributedLockKeyBuilder defaultDistributedLockKeyBuilder(BeanFactory beanFactory) {
        return new DefaultDistributedLockKeyBuilder(beanFactory);
    }


    private static RedisSerializer<?> buildRedisSerializer() {
        RedisSerializer<Object> json = RedisSerializer.json();
        // 解决 LocalDateTime 的序列化
        BeanWrapperImpl beanWrapper = new BeanWrapperImpl(json);
        ObjectMapper objectMapper = (ObjectMapper) beanWrapper.getPropertyValue("mapper");
        objectMapper.registerModules(new JavaTimeModule());
        return json;
    }


    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        // 创建 RedisTemplate 对象
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        // 设置 RedisConnection 工厂。它就是实现多种 Java Redis 客户端接入的秘密工厂。
        template.setConnectionFactory(factory);
        // 使用 String 序列化方式，序列化 KEY 。
        template.setKeySerializer(RedisSerializer.string());
        template.setHashKeySerializer(RedisSerializer.string());
        // 使用 JSON 序列化方式（库是 Jackson ），序列化 VALUE 。
        template.setValueSerializer(buildRedisSerializer());
        template.setHashValueSerializer(buildRedisSerializer());
        return template;
    }
}
