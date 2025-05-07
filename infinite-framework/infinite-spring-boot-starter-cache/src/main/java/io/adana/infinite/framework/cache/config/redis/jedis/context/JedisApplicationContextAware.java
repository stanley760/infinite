package io.adana.infinite.framework.cache.config.redis.jedis.context;

import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;

/**
 * @author stanley
 * @description:
 * @datetime 2025-04-21 16:07
 * @version: 1.0
 */
public class JedisApplicationContextAware implements ApplicationContextAware {

    private ApplicationContext applicationContext;

    // todo

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
    }
}
