package io.adana.infinite.framework.lock.service;

import io.adana.infinite.framework.common.utils.function.FunctionUtils;
import io.adana.infinite.framework.lock.domain.DistributedLockProperties;
import io.adana.infinite.framework.lock.domain.constant.DistributedLockConstant;
import java.util.Collections;
import java.util.Timer;
import java.util.TimerTask;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scripting.support.ResourceScriptSource;
import org.springframework.stereotype.Service;

/**
 * @author sakura
 * @date 2023-03-17 16:36
 */
@Slf4j
@Service("redisLockService")
@RequiredArgsConstructor
public class RedisLockServiceImpl implements DistributedLockService<String> {

    private final RedisTemplate<String, String> redisTemplate;

    private final DistributedLockProperties properties;

    /**
     * acquire the special lock.
     *
     * @param key the key
     * @param value the value
     * @param expireTime expiration date.
     * @param acquireLockTimeout the max time that allow to acquire the lock.
     * @return {@link java.lang.String}
     */
    @Override
    public String acquire(String key, String value, long expireTime, long acquireLockTimeout)
            throws Exception {
        long expire = expireTime <= 0 ? properties.getExpire() : expireTime;

        DefaultRedisScript<String> script = new DefaultRedisScript<>();
        script.setResultType(String.class);
        script.setScriptSource(new ResourceScriptSource(new ClassPathResource("lua/lock.lua")));
        // if it successed, the result would return the string is ok.
        String result =
                redisTemplate.execute(
                        script,
                        redisTemplate.getStringSerializer(),
                        redisTemplate.getStringSerializer(),
                        Collections.singletonList(key),
                        value,
                        expire);
        // the condition that is the variable of result must be equaled with "ok" and expiration
        // date is -1.
        FunctionUtils.right(
                        StringUtils.equals(result, DistributedLockConstant.FLAG_LOCK_SUCCESS)
                                && (expireTime == -1))
                .handle(() -> renew(expire, key, value));

        return result;
    }

    /**
     * release the special lock.
     *
     * @param key the key.
     * @param value the value
     * @param instance the lock instance.
     * @return {@link java.lang.Boolean}
     */
    @Override
    public Boolean release(String key, String value, String instance) {
        DefaultRedisScript<String> script = new DefaultRedisScript<>();
        script.setResultType(String.class);
        script.setScriptSource(new ResourceScriptSource(new ClassPathResource("lua/release.lua")));

        String result =
                redisTemplate.execute(
                        script,
                        redisTemplate.getStringSerializer(),
                        redisTemplate.getStringSerializer(),
                        Collections.singletonList(key),
                        value);
        return Boolean.parseBoolean(result);
    }

    /**
     * renew the expiration date.
     *
     * @param expireTime expiration date.
     * @param key the key.
     * @param value the value.
     */
    private void renew(long expireTime, String key, String value) {
        // execute the script of renew time.
        new Timer()
                .schedule(
                        new TimerTask() {
                            @Override
                            public void run() {
                                DefaultRedisScript<Boolean> redisScript =
                                        new DefaultRedisScript<>();
                                redisScript.setResultType(Boolean.class);
                                redisScript.setScriptSource(
                                        new ResourceScriptSource(
                                                new ClassPathResource("lua/renew.lua")));

                                Boolean result =
                                        redisTemplate.execute(
                                                redisScript,
                                                Collections.singletonList(key),
                                                value,
                                                String.valueOf(expireTime));
                                if (Boolean.TRUE.equals(result)) {
                                    renew(expireTime, key, value);
                                }
                            }
                            // 在成功获取锁后，续约在过期时间1/3的时候进行续约，保证了没完成业务处理完的情况下定时间隔更新续期时间
                        },
                        expireTime / 3);
    }
}
