package io.adana.infinite.framework.cache.common.core.support.generate;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public interface CacheNameGenerator {

    String generateCacheName(Method method, Object targetObject);

    String generateCacheName(Field field);
}
