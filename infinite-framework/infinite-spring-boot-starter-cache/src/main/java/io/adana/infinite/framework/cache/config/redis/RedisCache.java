package io.adana.infinite.framework.cache.config.redis;

import io.adana.infinite.framework.cache.config.constant.CacheConstant;
import io.adana.infinite.framework.common.utils.DateUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * @author sakura
 * @descprition
 * @function RedisCache
 * @date 2022/7/16 16:33
 */
@Slf4j
@Component
@SuppressWarnings({"unchecked", "unused"})
public class RedisCache<K, S, V> {

    private RedisTemplate<K, V> redisTemplate;

    @Autowired
    @Qualifier("redisTemplate")
    public void setRedisTemplate(RedisTemplate<K, V> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * the key expire in the time which set the value.
     *
     * @param key      key which stored in redis
     * @param timeout  timeout.
     * @param timeUnit the unit of time.
     */
    public boolean expire(K key, Long timeout, TimeUnit timeUnit) {
        try {
            if (timeout > 0) {
                redisTemplate.expire(key, timeout, timeUnit);
            }
            return true;
        } catch (Exception e) {
            log.error("expire fail:{}", e.getMessage(), e);
            return false;
        }
    }

    public Boolean expire(K key, Long timeout) {
        return redisTemplate.expire(key, Duration.ofMillis(timeout));
    }

    /**
     * the key expire in the time
     *
     * @param key  key which stored in redis
     * @param date {@link Date}
     */
    public boolean expireAt(K key, Date date) {
        try {
            if (date != null && !date.after(new Date())) {
                redisTemplate.expireAt(key, date);
            }
            return true;
        } catch (Exception e) {
            log.error("expire fail:{}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * the same function above the method
     *
     * @param key       the caching's key.
     * @param localDate the time with the type of localDate.
     */
    public void expireAt(K key, LocalDate localDate) {
        Objects.requireNonNull(localDate, "the date object must not be null.");
        expireAt(key, DateUtil.covertToDate(localDate));
    }

    /**
     * the same function above the method
     *
     * @param key           the caching's key.
     * @param localDateTime the time with the type of localDateTime.
     */
    public void expireAt(K key, LocalDateTime localDateTime) {
        ObjectUtils.requireNonEmpty(localDateTime, "the localDateTime must not be null.");
        expireAt(key, DateUtil.covertToDate(localDateTime));
    }

    /**
     * get the key is existed or not.
     *
     * @param key key which store in redis
     * @return {@link Boolean}
     */
    public boolean hasKey(K key) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(key));
        } catch (Exception e) {
            log.error("hasKey fail:{}", e.getMessage(), e);
            return false;
        }
    }

    public boolean hHasKey(K key, S item) {
        return redisTemplate.opsForHash().hasKey(key, item);
    }

    public Object hget(K key, S item) {
        return redisTemplate.opsForHash().get(key, item);
    }


    /**
     * remove the key
     *
     * @param key key which stored in redis
     */
    public void del(K... key) {
        if (key != null && key.length > 0) {
            if (key.length == 1) {
                redisTemplate.delete(key[0]);
            } else {
                redisTemplate.delete(Arrays.asList(key));
            }
        }
    }

    /**
     * rename the key in addition to the newKey not exists
     *
     * @param oldKey resource value
     * @param newKey destination value
     */
    public void renameKey(K oldKey, K newKey) {
        try {
            redisTemplate.rename(oldKey, newKey);
        } catch (Exception e) {
            log.error("rename fail:{}", e.getMessage(), e);
        }
    }

    /**
     * rename the key when new key is not existed.
     *
     * @param oldKey resource value
     * @param newKey destination value
     * @return {@link Boolean}
     */
    public boolean renameKeyIfAbsent(K oldKey, K newKey) {
        return Boolean.TRUE.equals(redisTemplate.renameIfAbsent(oldKey, newKey));
    }

    /**
     * get the value of the special key.
     *
     * @param key the key must be not null.
     * @return the value related of the key.
     */
    public V get(K key) {
        return key == null ? null : redisTemplate.opsForValue().get(key);
    }

    /**
     * get the life of key.
     *
     * @param key      key stored in redis
     * @param timeUnit the unit of time
     * @return {@link Long}
     */
    public Long getExpire(K key, TimeUnit timeUnit) {
        return redisTemplate.getExpire(key, timeUnit);
    }

    /**
     * set key-value on redis.
     *
     * @param key key must be not null
     * @param obj value must be not null.
     */
    public boolean set(final K key, final V obj) {
        return set(key, obj, CacheConstant.DEFAULT_EXPIRE, TimeUnit.SECONDS);
    }

    public boolean set(final K key, final V value, Long timeout) {
        try {
            if (timeout > 0) {
                set(key, value, timeout, TimeUnit.SECONDS);
            } else {
                set(key, value);
            }
            return true;
        } catch (Exception e) {
            log.error("set fail:{}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * set key-value with time on redis.
     *
     * @param key   key
     * @param value value
     * @param time  the key expiration timeout.
     * @param unit  the expired unit.
     */
    public boolean set(K key, V value, Long time, TimeUnit unit) {
        try {
            redisTemplate.opsForValue().set(key, value, time, unit);
            return true;
        } catch (Exception e) {
            log.error("set fail:{}", e.getMessage(), e);
            return false;
        }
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
    public boolean setIfAbsent(K key, V value, Long time, TimeUnit unit) {
        return Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(key, value, time, unit));
    }

    /**
     * set data with a list.
     *
     * @param key  key must be not null
     * @param data data must be not null
     * @return update count.
     */
    public Long setList(K key, List<V> data) {
        Long count = redisTemplate.opsForList().rightPushAll(key, data);
        return ObjectUtils.defaultIfNull(count, 0L);
    }

    /**
     * get value's data with a struct of list.
     *
     * @param key key must be not null.
     * @return {@link List}
     */
    public List<V> getList(K key) {
        return redisTemplate.opsForList().range(key, 0, CacheConstant.DEFAULT_NO_EXPIRE);
    }

    /**
     * set data with the struct of Map.
     *
     * @param key  key must be not null.
     * @param data data must be not null.
     */
    public boolean hmset(K key, Map<K, V> data) {
        Objects.requireNonNull(data);
        try {
            redisTemplate.opsForHash().putAll(key, data);
            return true;
        } catch (Exception e) {
            log.error("set hmset:{}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * 向一张hash表中放入数据,如果不存在将创建
     *
     * @param key   key must be not null.
     * @param item  item must be not null.
     * @param value value must be not null.
     */
    public void hset(K key, S item, V value) {
        redisTemplate.opsForHash().put(key, item, value);
    }

    /**
     * get the data using a key.
     *
     * @param key key must be not null
     * @return {@link Map}
     */
    public Map<K, V> hmget(K key) {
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
    public Collection<K> getKeys(K pattern) {
        return redisTemplate.keys(pattern);
    }
}
