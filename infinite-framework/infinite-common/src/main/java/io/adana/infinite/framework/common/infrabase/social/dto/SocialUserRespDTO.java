package io.adana.infinite.framework.common.infrabase.social.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 社交用户响应
 *
 * @author stanley
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "社交用户响应")
public class SocialUserRespDTO implements Serializable {

    @Schema(description = "社交平台类型", example = "10")
    private Integer socialType;

    @Schema(description = "社交用户 openid", example = "zsw")
    private String openid;

    @Schema(description = "社交用户昵称", example = "张三")
    private String nickname;

    @Schema(description = "社交用户头像", example = "https://xxx/avatar.jpg")
    private String avatar;

    @Schema(description = "关联的本地用户编号（未绑定时为 null）", example = "1024")
    private Long userId;
}
