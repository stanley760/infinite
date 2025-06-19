package io.adana.infinite.framework.cache.common.core.generate;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * @author stanley
 */
public interface CacheNameGenerator {

    String generateCacheName(Method method, Object targetObject);

    String generateCacheName(Field field);
}
