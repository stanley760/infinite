package io.adana.infinite.framework.cache.common.config.init;

import io.adana.infinite.framework.cache.core.builder.CacheBuilder;
import io.adana.infinite.framework.cache.core.domain.ConfigProperty;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.ConfigurableEnvironment;

/**
 * @author ywb
 * @description:
 * @date 2025-04-21 16:10
 * @version 1.0
 */
@Slf4j
public abstract class AbstractCacheInitialize<T extends CacheBuilder<T>>
        implements InitializingBean, CacheInit<T> {

    @Autowired protected ConfigurableEnvironment environment;

    private final ReentrantLock reentrantLock = new ReentrantLock();

    @Autowired protected AutoConfigureBeans<T> autoConfigureBeans;

    private volatile boolean initFlag = false;

    @Override
    public void afterPropertiesSet() throws Exception {
        List<String> cacheTypes = getCacheTypes();
        if (cacheTypes == null || cacheTypes.isEmpty()) {
            throw new IllegalStateException(
                    "getCacheTypes() must return non-empty list in "
                            + this.getClass().getSimpleName());
        }
        log.info("Initializing cache auto configuration for types: {}", cacheTypes);
        if (!initFlag) {
            reentrantLock.lock();
            try {
                if (!initFlag) {
                    process(
                            "infinite.cache.local.",
                            autoConfigureBeans.getLocalCacheBuilders(),
                            true);
                    process(
                            "infinite.cache.remote.",
                            autoConfigureBeans.getRemoteCacheBuilders(),
                            false);
                    initFlag = true;
                }
            } finally {
                reentrantLock.unlock();
            }
        }
    }

    private void process(String prefix, Map<String, CacheBuilder<T>> cacheBuilders, boolean local) {
        ConfigProperty resolver = new ConfigProperty(environment, prefix);
        Map<String, Object> m = resolver.getProperties();
        Set<String> cacheGroups = resolver.directChildrenKeys();
        List<String> typeNames = getCacheTypes();
        log.info("Processing cache types: {}", typeNames);

        for (String group : cacheGroups) {
            final Object configType = m.get(group + ".type");
            boolean match = typeNames.stream().anyMatch((tn) -> tn.equals(configType));
            if (!match) {
                continue;
            }
            ConfigProperty ct = resolver.subTree(group + ".");
            log.info("init cache area {} , type= {}", group, typeNames.get(0));
            CacheBuilder<T> c = initCache(ct, local ? "local." + group : "remote." + group);
            cacheBuilders.put(group, c);
        }
    }
}
