package io.adana.infinite.framework.cache.core.template;

import io.adana.infinite.framework.cache.core.domain.enums.CacheType;
import io.adana.infinite.framework.cache.core.domain.enums.RefreshPolicy;
import io.adana.infinite.framework.cache.core.function.CacheLoader;
import java.time.Duration;
import java.util.function.Function;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author stanley
 * @description:
 * @date 2025-05-21 14:23
 * @version 1.0
 */
@Builder(builderClassName = "Builder", toBuilder = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuickJavaConfig {
    @lombok.Builder.Default private String groupName = "default";
    private String name;
    private Duration expire;
    private Duration localExpire;
    private Integer localLimit;
    private CacheType cacheType;
    private Boolean syncLocal;
    private Function<Object, Object> keyConvertor;
    private Function<Object, byte[]> valueEncoder;
    private Function<byte[], Object> valueDecoder;
    private Boolean cacheNullValue;
    private Boolean penetrationProtect;
    private Duration penetrationProtectTimeout;
    private RefreshPolicy refreshPolicy;
    private CacheLoader<?, ?> loader;

    public static Builder newBuilder(String name) {
        return new Builder().groupName("default").name(name);
    }

    public static Builder newBuilder(String groupName, String name) {
        return new Builder().groupName(groupName).name(name);
    }
}
