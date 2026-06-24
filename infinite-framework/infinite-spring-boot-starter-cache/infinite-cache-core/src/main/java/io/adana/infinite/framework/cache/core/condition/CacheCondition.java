package io.adana.infinite.framework.cache.core.condition;

import io.adana.infinite.framework.cache.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.core.domain.ConfigProperty;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.type.AnnotatedTypeMetadata;

/**
 * @author stanley
 * @description: the condition of cache type.
 * @date 2025-05-14 14:31
 * @version 1.0
 */
@SuppressWarnings("nullness")
public abstract class CacheCondition implements Condition {

    private final String[] cacheTypes;

    public CacheCondition(String... cacheTypes) {
        Objects.requireNonNull(cacheTypes, "Cache type must be existed.");
        this.cacheTypes = cacheTypes;
    }

    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        if (cacheTypes.length == 0) {
            throw new IllegalArgumentException("Cache type must be existed.");
        }
        ConfigProperty ct =
                new ConfigProperty(
                        (ConfigurableEnvironment) context.getEnvironment(),
                        CacheConstant.PREFIX + ".");
        return match(ct, CacheConstant.LOCAL + ".") || match(ct, CacheConstant.REMOTE + ".");
    }

    private boolean match(ConfigProperty ct, String prefix) {
        List<String> cacheTypesList = Arrays.asList(cacheTypes);

        Map<String, Object> m = ct.subTree(prefix).getProperties();
        Set<String> cacheAreaNames =
                m.keySet().stream()
                        .map(s -> s.substring(0, s.indexOf('.')))
                        .collect(Collectors.toSet());

        return cacheAreaNames.stream()
                .anyMatch(s -> cacheTypesList.contains(m.get(s + "." + CacheConstant.TYPE)));
    }
}
