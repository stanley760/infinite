package io.adana.infinite.framework.cache.config.init;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.ConfigurableEnvironment;

/**
 * @author ywb
 * @description:
 * @datetime 2025-04-21 16:10
 * @version: 1.0
 */
@Slf4j
@RequiredArgsConstructor
public abstract class AbstractCacheConfigInitialize implements InitializingBean {


    protected final ConfigurableEnvironment environment;

    @Override
    public void afterPropertiesSet() throws Exception {

    }
}
