package io.adana.infinite.framework.cache.common.core.cache.support.decoder;

import java.util.function.Function;

/**
 * @author stanley
 */
public interface ValueDecoder extends Function<byte[], Object> {

    /**
     * 是否使用唯一标识号
     */
    boolean useIdentityNumber();
}
