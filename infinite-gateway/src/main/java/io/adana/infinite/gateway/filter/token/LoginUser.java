package io.adana.infinite.gateway.filter.token;

import io.adana.infinite.framework.common.domain.enums.UserTypeEnum;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import lombok.Data;

/**
 * 登录用户信息
 *
 * @author abc
 */
@Data
public class LoginUser {

    /** 用户编号 */
    private Long id;

    /**
     * 用户类型
     *
     * <p>关联 {@link UserTypeEnum}
     */
    private Integer userType;

    /** 额外的用户信息 */
    private Map<String, String> info;

    /** 租户编号 */
    private Long tenantId;

    /** 授权范围 */
    private List<String> scopes;

    // ========== 上下文 ==========
    /** 过期时间 */
    private LocalDateTime expiresTime;
}
