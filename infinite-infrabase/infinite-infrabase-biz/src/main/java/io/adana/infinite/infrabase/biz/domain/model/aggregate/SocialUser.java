package io.adana.infinite.infrabase.biz.domain.model.aggregate;

import io.adana.infinite.framework.web.domain.aggregate.AggregateRoot;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.SocialUserId;
import lombok.Getter;

/**
 * 社交用户聚合根
 *
 * <p>存储第三方平台返回的用户信息（openid/token/nickname/avatar）。 同一平台同一 openid 仅保留一条记录；code+state 用于二次查询避免重复换取。
 *
 * @author stanley
 */
@Getter
public class SocialUser extends AggregateRoot {

    private SocialUserId socialUserId;

    private final Integer type;
    private String openid;
    private String token;
    private String rawTokenInfo;
    private String nickname;
    private String avatar;
    private String rawUserInfo;
    private String code;
    private String state;

    private SocialUser(Integer type, String openid) {
        super();
        this.type = type;
        this.openid = openid;
    }

    public static SocialUser create(Integer type, String openid) {
        return new SocialUser(type, openid);
    }

    public void assignId(SocialUserId socialUserId) {
        if (this.socialUserId != null) {
            throw new IllegalStateException("SocialUserId already assigned");
        }
        this.socialUserId = socialUserId;
    }

    /** 更新社交用户授权信息 */
    public void updateAuthInfo(
            String code,
            String state,
            String token,
            String rawTokenInfo,
            String nickname,
            String avatar,
            String rawUserInfo) {
        this.code = code;
        this.state = state;
        this.token = token;
        this.rawTokenInfo = rawTokenInfo;
        this.nickname = nickname;
        this.avatar = avatar;
        this.rawUserInfo = rawUserInfo;
    }

    // ===== DB 恢复 setter =====

    public SocialUser setOpenid(String openid) {
        this.openid = openid;
        return this;
    }

    public SocialUser setToken(String token) {
        this.token = token;
        return this;
    }

    public SocialUser setRawTokenInfo(String rawTokenInfo) {
        this.rawTokenInfo = rawTokenInfo;
        return this;
    }

    public SocialUser setNickname(String nickname) {
        this.nickname = nickname;
        return this;
    }

    public SocialUser setAvatar(String avatar) {
        this.avatar = avatar;
        return this;
    }

    public SocialUser setRawUserInfo(String rawUserInfo) {
        this.rawUserInfo = rawUserInfo;
        return this;
    }

    public SocialUser setCode(String code) {
        this.code = code;
        return this;
    }

    public SocialUser setState(String state) {
        this.state = state;
        return this;
    }
}
