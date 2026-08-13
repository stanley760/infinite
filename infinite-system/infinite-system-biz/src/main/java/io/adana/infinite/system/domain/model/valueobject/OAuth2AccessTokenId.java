package io.adana.infinite.system.domain.model.valueobject;

import io.adana.infinite.framework.web.domain.valueobject.LongId;

/**
 * OAuth2 访问令牌ID值对象
 *
 * @author stanley
 */
public class OAuth2AccessTokenId extends LongId {

    public OAuth2AccessTokenId(Long value) {
        super(value);
    }
}
