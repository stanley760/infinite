package io.adana.infinite.infrabase.biz.infrastructure.persistence.po;

import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.mybatisflex.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 社交用户绑定 PO
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Table("t_infra_social_user_bind")
public class SocialUserBindEntity extends BaseEntity<SocialUserBindEntity> {

    private Long userId;
    private Integer userType;
    private Long socialUserId;
    private Integer socialType;
}
