package io.adana.infinite.system.interfaces.admin.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 登录响应
 *
 * @author stanley
 */
@Data
@Schema(description = "登录响应")
public class AuthLoginRespVO implements Serializable {

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "访问令牌")
    private String accessToken;

    @Schema(description = "刷新令牌")
    private String refreshToken;

    @Schema(description = "过期时间")
    private LocalDateTime expiresTime;
}
