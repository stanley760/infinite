package io.adana.infinite.framework.cache.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CachingConfigurerSupport;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.*;
import org.springframework.data.redis.serializer.RedisSerializer;

/**
 * @author sakura
 * @version 1.1
 * @date 2020-02-19 10:45
 * @description RedisConfig
 * @Scope infinite-admin
 */
@EnableCaching
@AutoConfiguration
@ConditionalOnClass(RedisCache.class)
@ComponentScan(basePackages = {"io.adana.infinite.framework.cache.*"})
public class RedisConfig extends CachingConfigurerSupport {

    public static RedisSerializer<?> buildRedisSerializer() {
        RedisSerializer<Object> json = RedisSerializer.json();
        // 解决 LocalDateTime 的序列化
        BeanWrapperImpl beanWrapper = new BeanWrapperImpl(json);
        ObjectMapper objectMapper = (ObjectMapper) beanWrapper.getPropertyValue("mapper");
        objectMapper.registerModules(new JavaTimeModule());
        return json;
    }

    @Bean
    public CacheManager cacheManager(RedisConnectionFactory redisConnectionFactory) {
        return RedisCacheManager.create(redisConnectionFactory);
    }

    @Bean("redisCusTemplate")
    public RedisTemplate<String, Object> redisCusTemplate(RedisConnectionFactory factory) {
        // 创建 RedisTemplate 对象
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        // 设置 RedisConnection 工厂。😈 它就是实现多种 Java Redis 客户端接入的秘密工厂。感兴趣的胖友，可以自己去撸下。
        template.setConnectionFactory(factory);
        // 使用 String 序列化方式，序列化 KEY 。
        template.setKeySerializer(RedisSerializer.string());
        template.setHashKeySerializer(RedisSerializer.string());
        // 使用 JSON 序列化方式（库是 Jackson ），序列化 VALUE 。
        template.setValueSerializer(buildRedisSerializer());
        template.setHashValueSerializer(buildRedisSerializer());
        return template;
    }

    /**
     * operate the data struct of type which is hash.
     *
     * @param redisTemplate {@link org.springframework.data.redis.core.RedisTemplate}
     * @return {@link HashOperations}
     */
    @Bean
    public HashOperations<String, String, Object> hashOperations(RedisTemplate<String, Object> redisTemplate) {
        return redisTemplate.opsForHash();
    }

    /**
     * operate the data of the type which is String.
     *
     * @param redisTemplate {@link RedisTemplate}
     * @return {@link ValueOperations}
     */
    @Bean
    public ValueOperations<String, Object> valueOperations(RedisTemplate<String, Object> redisTemplate) {
        return redisTemplate.opsForValue();
    }

    /**
     * operate the data of the type which is list
     *
     * @param redisTemplate {@link RedisTemplate}
     * @return {@link ListOperations}
     */
    @Bean
    public ListOperations<String, Object> listOperations(RedisTemplate<String, Object> redisTemplate) {
        return redisTemplate.opsForList();
    }

    /**
     * operate the data of the type which is set for no sorted.
     *
     * @param redisTemplate {@link RedisTemplate}
     * @return {@link SetOperations}
     */
    @Bean
    public SetOperations<String, Object> setOperations(RedisTemplate<String, Object> redisTemplate) {
        return redisTemplate.opsForSet();
    }

    /**
     * operate the data of the type which is ZSet for sorted.
     *
     * @param redisTemplate {@link RedisTemplate}
     * @return {@link ZSetOperations}
     */
    @Bean
    public ZSetOperations<String, Object> zSetOperations(RedisTemplate<String, Object> redisTemplate) {
        return redisTemplate.opsForZSet();
    }
}
