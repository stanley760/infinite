package io.adana.infinite.common.web.domain.consts;

/**
 * @author ywb
 * @version 1.0
 * @description common-constant class
 * @date 2020/12/21 11:22
 */
public class CommonConstant {
    /**
     * algorithm's name
     */
    public static final String KEY_ALGORITHM = "RSA";
    /**
     * algorithm's signature
     */
    public static final String SIGNATURE_ALGORITHM = "MD5withRSA";

    /**
     * public key
     */
    public static final String PUBLIC_KEY = "RSA_PUBLIC_KEY";

    /**
     * private key
     */
    public static final String PRIVATE_KEY = "RSA_PRIVATE_KEY";

    /**
     * token type --- jwt
     */
    public static final String TOKEN_TYPE = "JWT_";

    /**
     * token type --- session(need to set value that is suited for distributed and microservice project)
     */
    public static final String TOKEN_TYPE_SESSION = "SESSION_";


    public static final String COMMON_ACCESS_FORBIDDEN = "COMMON_ACCESS_FORBIDDEN";


    public static final String PROJECT_COMMON_NAME = "infinite";

    public static final Long SYSTEM_USER_ID = 1L;

    public static final String SYSTEM_USER_NAME = "system_user";

    public static final Long SYSTEM_DEPT_ID = 1L;

    public static final String SERVICE_VERSION = "1.0.0";
}
