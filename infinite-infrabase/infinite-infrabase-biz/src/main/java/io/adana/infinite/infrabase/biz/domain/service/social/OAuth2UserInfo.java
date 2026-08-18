package io.adana.infinite.infrabase.biz.domain.service.social;

import lombok.Builder;
import lombok.Data;

/**
 * OAuth2 第三方平台用户信息（领域内部传输对象）
 *
 * @author stanley
 */
@Data
@Builder
public class OAuth2UserInfo {
    private String openid;
    private String nickname;
    private String avatar;
    private String accessToken;
    private String rawTokenInfo;
    private String rawUserInfo;
}
