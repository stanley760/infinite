package io.adana.infinite.infrabase.biz.infrastructure.persistence.po;

import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.mybatisflex.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 社交用户 PO
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Table("t_infra_social_user")
public class SocialUserEntity extends BaseEntity<SocialUserEntity> {

    private Integer type;
    private String openid;
    private String token;
    private String rawTokenInfo;
    private String nickname;
    private String avatar;
    private String rawUserInfo;
    private String code;
    private String state;
}
