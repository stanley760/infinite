package io.adana.infinite.system.application.command.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/**
 * 修改密码命令
 *
 * <p>CQRS命令端 - 用于用户修改自己的密码
 *
 * @author stanley
 */
@Data
@Schema(description = "修改密码命令")
public class UserPasswordChangeCommand implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "用户ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @Schema(description = "旧密码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "旧密码不能为空")
    private String oldPassword;

    @Schema(description = "新密码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "新密码不能为空")
    @Size(min = 6, max = 30, message = "密码长度为6-30个字符")
    private String newPassword;

    @Schema(description = "操作者ID", hidden = true)
    private Long operatorId;
}
