package io.adana.infinite.system.domain.model.valueobject;

import io.adana.infinite.framework.web.domain.valueobject.LongId;

/**
 * OAuth2 刷新令牌ID值对象
 *
 * @author stanley
 */
public class OAuth2RefreshTokenId extends LongId {

    public OAuth2RefreshTokenId(Long value) {
        super(value);
    }
}
