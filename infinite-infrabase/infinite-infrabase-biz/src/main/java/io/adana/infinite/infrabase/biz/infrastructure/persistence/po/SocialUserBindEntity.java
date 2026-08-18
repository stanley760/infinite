package io.adana.infinite.infrabase.biz.infrastructure.persistence.po;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 社交用户绑定 PO
 *
 * @author stanley
 */
@Data
@Table("t_infra_social_user_bind")
public class SocialUserBindEntity {

    @Id(keyType = KeyType.Auto)
    private Long id;

    private Long userId;
    private Integer userType;
    private Long socialUserId;
    private Integer socialType;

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
