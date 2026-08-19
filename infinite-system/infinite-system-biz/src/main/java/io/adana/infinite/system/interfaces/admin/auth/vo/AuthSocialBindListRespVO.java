package io.adana.infinite.system.interfaces.admin.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import lombok.Data;

/**
 * 已绑定社交账号列表项
 *
 * @author stanley
 */
@Data
@Schema(description = "已绑定社交账号信息")
public class AuthSocialBindListRespVO implements Serializable {

    @Schema(description = "社交平台类型", example = "10")
    private Integer socialType;

    @Schema(description = "社交用户 openid", example = "zsw")
    private String openid;

    @Schema(description = "社交用户昵称", example = "张三")
    private String nickname;

    @Schema(description = "社交用户头像", example = "https://xxx/avatar.jpg")
    private String avatar;
}
