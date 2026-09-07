package io.adana.infinite.infrabase.biz.infrastructure.persistence.po;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 登录日志 PO
 *
 * @author stanley
 */
@Data
@Table("t_infra_login_log")
public class LoginLogEntity {

    @Id(keyType = KeyType.Generator, value = "definedId")
    private Long id;

    private Long userId;
    private Integer userType;
    private String username;
    private Integer logType;
    private Boolean success;
    private String failReason;
    private String clientIp;
    private String userAgent;
    private LocalDateTime loginTime;

    @Column(onInsertValue = "now()")
    private LocalDateTime createTime;
}
