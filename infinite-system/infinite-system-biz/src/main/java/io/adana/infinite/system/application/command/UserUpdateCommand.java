package io.adana.infinite.system.application.command;

import io.adana.infinite.system.dto.enums.GenderEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Data;

/**
 * 更新用户命令
 *
 * <p>CQRS命令端 - 用于更新用户信息
 *
 * @author stanley
 */
@Data
@Schema(description = "更新用户命令")
public class UserUpdateCommand implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "用户ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @Schema(description = "昵称")
    private String nickName;

    @Schema(description = "性别", implementation = GenderEnum.class)
    private GenderEnum gender;

    @Schema(description = "邮箱")
    private String email;

    @Schema(description = "手机号")
    private String phone;

    @Schema(description = "详细地址")
    private String detailAddress;

    @Schema(description = "部门ID")
    private Long deptId;

    @Schema(description = "角色ID列表")
    private List<Long> roleIds;

    @Schema(description = "操作者ID", hidden = true)
    private Long operatorId;

    @Schema(description = "操作者名称", hidden = true)
    private String operatorName;
}
