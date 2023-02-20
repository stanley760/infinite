package io.adana.infinite.common.dependencies.domain.consts;

/**
 * @author sakura
 * @version 1.0
 * @description the constant characters within request's header
 * @date 2020/10/30 15:44
 */
public class HeaderConstant {

    public static final String REQ_HEAD_CONS = "token";

    public static final String TOKEN_HEADER = "Authorization";

    public static final String TOKEN_PREFIX = "Bearer ";

    private HeaderConstant() {
        // nothing to do.
    }
}
