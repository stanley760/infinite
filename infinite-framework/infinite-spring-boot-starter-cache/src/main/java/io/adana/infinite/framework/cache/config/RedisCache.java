package io.adana.infinite.framework.cache.config;


import io.adana.infinite.framework.common.domain.consts.CacheConstant;
import io.adana.infinite.framework.common.utils.DateUtil;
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
@SuppressWarnings({"unchecked", "unused"})
public class RedisCache<K, V> {

    private RedisTemplate<K, V> redisTemplate;

    @Autowired
    @Qualifier("redisTemplate")
    public void setRedisTemplate(RedisTemplate<K, V> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * get the key is existed or not.
     *
     * @param key key which store in redis
     * @return {@link Boolean}
     */
    public boolean hasKey(K key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    /**
     * rename the key in addition to the newKey not exists
     *
     * @param oldKey resource value
     * @param newKey destination value
     */
    public void renameKey(K oldKey, K newKey) {
        redisTemplate.rename(oldKey, newKey);
    }

    /**
     * rename the key when new key is not existed.
     *
     * @param oldKey resource value
     * @param newKey destination value
     * @return {@link Boolean}
     */
    public boolean renameKeyHasNot(K oldKey, K newKey) {
        return Boolean.TRUE.equals(redisTemplate.renameIfAbsent(oldKey, newKey));
    }

    /**
     * remove the key
     *
     * @param key key which stored in redis
     */
    public void deleteKey(K key) {
        redisTemplate.delete(key);
    }

    /**
     * remove the key in batch
     *
     * @param keys some keys which stored in redis
     */
    public void deleteKeys(K... keys) {
        Set<K> keySet = Stream.of(keys).collect(Collectors.toSet());
        redisTemplate.delete(keySet);
    }

    /**
     * the key expire in the time which set the value.
     *
     * @param key      key which stored in redis
     * @param timeout  timeout.
     * @param timeUnit the unit of time.
     */
    public void expireKey(K key, Long timeout, TimeUnit timeUnit) {
        redisTemplate.expire(key, timeout, timeUnit);
    }

    /**
     * the key expire in the time
     *
     * @param key  key which stored in redis
     * @param date {@link Date}
     */
    public void expireKeyInTime(K key, Date date) {
        redisTemplate.expireAt(key, date);
    }

    /**
     * the same function above the method
     *
     * @param key       the caching's key.
     * @param localDate the time with the type of localDate.
     */
    public void expireKeyInTime(K key, LocalDate localDate) {
        Objects.requireNonNull(localDate, "the date object must not be null.");
        redisTemplate.expireAt(key, DateUtil.covertToDate(localDate));
    }

    /**
     * the same function above the method
     *
     * @param key           the caching's key.
     * @param localDateTime the time with the type of localDateTime.
     */
    public void expireKeyInTime(K key, LocalDateTime localDateTime) {
        ObjectUtils.requireNonEmpty(localDateTime, "the localDateTime must not be null.");
        redisTemplate.expireAt(key, DateUtil.covertToDate(localDateTime));
    }

    /**
     * get the value of the special key.
     *
     * @param key the key must be not null.
     * @return the value related of the key.
     */
    public V getValue(K key) {
        return redisTemplate.opsForValue().get(key);
    }

    /**
     * get the life of key.
     *
     * @param key      key stored in redis
     * @param timeUnit the unit of time
     * @return {@link Long}
     */
    public Long getKeyExpire(K key, TimeUnit timeUnit) {
        return redisTemplate.getExpire(key, timeUnit);
    }

    /**
     * set key-value on redis.
     *
     * @param key key must be not null
     * @param obj value must be not null.
     */
    public void setValue(final K key, final V obj) {
        redisTemplate.opsForValue().set(key, obj, CacheConstant.DEFAULT_EXPIRE, TimeUnit.SECONDS);
    }

    /**
     * set key-value with time on redis.
     *
     * @param key   key
     * @param value value
     * @param time  the key expiration timeout.
     * @param unit  the expired unit.
     */
    public void setValue(K key, V value, Long time, TimeUnit unit) {
        redisTemplate.opsForValue().set(key, value, time, unit);
    }

    /**
     * Set {@code key} to hold the string {@code value} and expiration {@code timeout} if {@code key} is absent.
     *
     * @param key   must not be {@literal null}.
     * @param value must not be {@literal null}.
     * @param time  the key expiration timeout.
     * @param unit  must not be {@literal null}.
     *              return {@literal null} when used in pipeline / transaction.
     */
    public Boolean setValueIfAbsent(K key, V value, Long time, TimeUnit unit) {
        return redisTemplate.opsForValue().setIfAbsent(key, value, time, unit);
    }

    /**
     * set data with a list.
     *
     * @param key  key must be not null
     * @param data data must be not null
     * @return update count.
     */
    public Long setValueList(K key, List<V> data) {
        Long count = redisTemplate.opsForList().rightPushAll(key, data);
        return ObjectUtils.defaultIfNull(count, 0L);
    }

    /**
     * get value's data with a struct of list.
     *
     * @param key key must be not null.
     * @return {@link List}
     */
    public List<V> getValueList(K key) {
        return redisTemplate.opsForList().range(key, 0, CacheConstant.DEFAULT_NO_EXPIRE);
    }

    /**
     * set data with the struct of Map.
     *
     * @param key  key must be not null.
     * @param data data must be not null.
     */
    public void setValueMap(K key, Map<K, V> data) {
        Objects.requireNonNull(data);
        redisTemplate.opsForHash().putAll(key, data);
    }

    /**
     * get the data using a key.
     *
     * @param key key must be not null
     * @return {@link Map}
     */
    public Map<K, V> getValueMap(K key) {
        return (Map<K, V>) redisTemplate.opsForHash().entries(key);
    }

    /**
     * permanent key , remove the expired time
     *
     * @param key key stored in redis
     */
    public void persistentKey(K key) {
        redisTemplate.persist(key);
    }

    /**
     * Find all keys matching the given {@code pattern}.
     *
     * @param pattern must not be {@literal null}.
     * @return {@literal null} when used in pipeline / transaction.
     */
    public Collection<K> getKeyNames(K pattern) {
        return redisTemplate.keys(pattern);
    }
}
