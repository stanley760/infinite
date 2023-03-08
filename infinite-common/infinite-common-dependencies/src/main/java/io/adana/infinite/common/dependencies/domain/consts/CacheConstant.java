package io.adana.infinite.common.dependencies.domain.consts;

/**
 * @author sakura
 * @description: the constant class about caching system.
 * @datetime 2022-11-03 10:37
 * @version: 1.0
 */
public class CacheConstant {

    public static final String USER_PREFIX_NAME = "USER";

    /**
     * the default value of expiration.
     */
    public static final long DEFAULT_EXPIRE = 60*60*24L;


    public static final long DEFAULT_NO_EXPIRE = -1;

    private CacheConstant() {
        // nothing
    }
}
