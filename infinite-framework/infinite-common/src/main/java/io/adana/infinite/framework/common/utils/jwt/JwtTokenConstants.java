package io.adana.infinite.framework.common.utils.jwt;

/**
 * JWT 令牌（RS256 签发 / 本地验签）的公共约定：claim 键名 + 吊销版本 Redis key
 *
 * <p>签发方（system）与校验方（网关 / security-starter）共用，键名两侧必须一致。
 */
public final class JwtTokenConstants {

    /** 用户类型 claim */
    public static final String CLAIM_USER_TYPE = "utp";

    /** 租户 ID claim（必填，缺失即拒） */
    public static final String CLAIM_TENANT_ID = "tid";

    /** 客户端 ID claim（OAuth2 clientId） */
    public static final String CLAIM_CLIENT_ID = "aud";

    /** scopes claim */
    public static final String CLAIM_SCOPES = "scp";

    /** 令牌版本 claim（吊销锚点，比对 user.token_version） */
    public static final String CLAIM_TOKEN_VERSION = "ver";

    /** 吊销版本快照 Redis key 前缀：token:ver:{userId}:{userType} -> JSON {@link TokenVersionSnapshotDTO} */
    public static final String TOKEN_VER_REDIS_KEY_PREFIX = "token:ver:";

    private JwtTokenConstants() {}

    /**
     * 构造吊销版本快照的 Redis key
     *
     * @param userId 用户 ID
     * @param userType 用户类型
     * @return token:ver:{userId}:{userType}
     */
    public static String tokenVerRedisKey(Long userId, Integer userType) {
        return TOKEN_VER_REDIS_KEY_PREFIX + userId + ":" + userType;
    }
}
