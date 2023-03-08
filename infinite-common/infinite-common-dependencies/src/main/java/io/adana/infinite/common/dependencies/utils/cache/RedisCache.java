package io.adana.infinite.common.dependencies.utils.cache;


import io.adana.infinite.common.dependencies.domain.consts.CacheConstant;
import io.adana.infinite.common.dependencies.utils.DateUtil;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * @author sakura
 * @descprition
 * @function RedisCache
 * @date 2022/7/16 16:33
 */
@Component
@SuppressWarnings("unchecked")
public class RedisCache {

    private RedisTemplate redisTemplate;

    @Autowired
    @Qualifier("redisCusTemplate")
    public void setRedisTemplate(RedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * get the key is existed or not.
     *
     * @param key key which store in redis
     * @return {@link Boolean}
     */
    public boolean hasKey(String key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    /**
     * rename the key in addition to the newKey not exists
     *
     * @param oldKey resource value
     * @param newKey destination value
     */
    public void renameKey(String oldKey, String newKey) {
        redisTemplate.rename(oldKey, newKey);
    }

    /**
     * rename the key when new key is not existed.
     *
     * @param oldKey resource value
     * @param newKey destination value
     * @return {@link Boolean}
     */
    public boolean renameKeyHasNot(String oldKey, String newKey) {
        return Boolean.TRUE.equals(redisTemplate.renameIfAbsent(oldKey, newKey));
    }

    /**
     * remove the key
     *
     * @param key key which stored in redis
     */
    public void deleteKey(String key) {
        redisTemplate.delete(key);
    }

    /**
     * remove the key in batch
     *
     * @param keys some keys which stored in redis
     */
    public void deleteKey(String... keys) {
        Set<String> keySet = Stream.of(keys).collect(Collectors.toSet());
        redisTemplate.delete(keySet);
    }

    /**
     * the key expire in the time which set the value.
     *
     * @param key key which stored in redis
     * @param timeout  timeout.
     * @param timeUnit the unit of time.
     */
    public void expireKey(String key, long timeout, TimeUnit timeUnit) {
        redisTemplate.expire(key, timeout, timeUnit);
    }

    /**
     * the key expire in the time
     *
     * @param key key which stored in redis
     * @param date {@link Date}
     */
    public void expireKeyInTime(String key, Date date) {
        redisTemplate.expireAt(key, date);
    }

    /**
     * the same function above the method
     *
     * @param key   the caching's key.
     * @param localDate the time with the type of localDate.
     */
    public void expireKeyInTime(String key, LocalDate localDate) {
        Objects.requireNonNull(localDate, "the date object must not be null.");
        redisTemplate.expireAt(key, DateUtil.covertToDate(localDate));
    }

    /**
     * the same function above the method
     *
     * @param key   the caching's key.
     * @param localDateTime the time with the type of localDateTime.
     */
    public void expireKeyInTime(String key, LocalDateTime localDateTime) {
        ObjectUtils.requireNonEmpty(localDateTime, "the localDateTime must not be null.");
        redisTemplate.expireAt(key, DateUtil.covertToDate(localDateTime));
    }

    /**
     * get the value of the special key.
     *
     * @param key the key must be not null.
     * @return  the value related of the key.
     * @param <T> the generic type.
     */
    public <T> T getCacheObj(String key) {
        return (T) redisTemplate.opsForValue().get(key);
    }

    /**
     * get the life of key.
     *
     * @param key key stored in redis
     * @param timeUnit the unit of time
     * @return {@link Long}
     */
    public long getKeyExpire(String key, TimeUnit timeUnit) {
        return redisTemplate.getExpire(key,timeUnit);
    }

    /**
     * set key-value on redis.
     *
     * @param key key must be not null
     * @param obj value must be not null.
     * @param <T> generic type.
     */
    public <T> void setCacheObj(final String key, final T obj) {
        redisTemplate.opsForValue().set(key, obj, CacheConstant.DEFAULT_EXPIRE, TimeUnit.SECONDS);
    }

    /**
     * set key-value with time on redis.
     *
     * @param key   key
     * @param obj   value
     * @param time  the key expiration timeout.
     * @param unit  the expired unit.
     * @param <T>   generic type
     */
    public <T> void setCacheObj(String key, T obj, long time, TimeUnit unit) {
        redisTemplate.opsForValue().set(key, obj, time, unit);
    }

    /**
     * set data with a list.
     *
     * @param key   key must be not null
     * @param data  data must be not null
     * @return      update count.
     * @param <T>   generic type.
     */
    public <T> long setCacheValList(String key, List<T> data) {
        Long count = redisTemplate.opsForList().rightPushAll(key, data);
        return ObjectUtils.defaultIfNull(count, 0L);
    }

    /**
     * get value's data with a struct of list.
     *
     * @param key   key must be not null.
     * @return  {@link List}
     * @param <T> generic type
     */
    public <T> List<T> getCacheValList(String key) {
        return redisTemplate.opsForList().range(key, 0, CacheConstant.DEFAULT_NO_EXPIRE);
    }

    /**
     * set data with the struct of Map.
     *
     * @param key   key must be not null.
     * @param data  data must be not null.
     * @param <T>   generic key.
     */
    public <T> void setCacheObjMap(String key, Map<String, T> data) {
        Objects.requireNonNull(data);
        redisTemplate.opsForHash().putAll(key, data);
    }

    /**
     * get the data using a key.
     *
     * @param key   key must be not null
     * @return      {@link Map}
     */
    public <T> Map<String, T> getCacheObjMap(String key) {
        return redisTemplate.opsForHash().entries(key);
    }

    /**
     * permanent key , remove the expired time
     *
     * @param key key stored in redis
     */
    public void persistKey(String key) {
        redisTemplate.persist(key);
    }

    /**
     * Find all keys matching the given {@code pattern}.
     *
     * @param pattern must not be {@literal null}.
     * @return {@literal null} when used in pipeline / transaction.
     */
    public Collection<String> getKeyNames(String pattern) {
        return redisTemplate.keys(pattern);
    }
}
