package io.adana.infinite.infrabase.biz.infrastructure.persistence.po;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 社交用户 PO
 *
 * @author stanley
 */
@Data
@Table("t_infra_social_user")
public class SocialUserEntity {

    @Id(keyType = KeyType.Auto)
    private Long id;

    private Integer type;
    private String openid;
    private String token;
    private String rawTokenInfo;
    private String nickname;
    private String avatar;
    private String rawUserInfo;
    private String code;
    private String state;

    @Column(onInsertValue = "now()")
    private LocalDateTime createTime;

    @Column(onInsertValue = "now()", onUpdateValue = "now()")
    private LocalDateTime updateTime;

    @Column(isLarge = true)
    private String creator;

    @Column(isLarge = true)
    private String updater;

    @Column(isLogicDelete = true)
    private Integer deleted;
}
