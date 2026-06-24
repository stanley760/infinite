package io.adana.infinite.system.dto.command;

import io.adana.infinite.framework.common.validation.EnumValid;
import io.adana.infinite.system.dto.enums.UserStatusEnum;
import io.adana.infinite.system.dto.enums.UserStatusOperationEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/**
 * 用户状态变更命令
 *
 * <p>CQRS命令端 - 用于变更用户状态（启用/禁用/锁定/解锁）
 *
 * <p>使用 {@link UserStatusEnum} 表达操作语义而非魔法数字， 由聚合根 {@code User}
 * 的行为方法（enable/disable/lock/unlock）来执行和校验。
 */
@Data
@Schema(description = "用户状态变更命令")
public class UserStatusChangeCommand implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "用户ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @Schema(
            description = "状态操作 (ENABLE-启用 DISABLE-禁用 LOCK-锁定 UNLOCK-解锁)",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "状态操作不能为空")
    @EnumValid(value = UserStatusOperationEnum.class, message = "用户状态必须是 {value}")
    private UserStatusOperationEnum operation;

    @Schema(description = "操作者ID", hidden = true)
    private Long operatorId;

    @Schema(description = "操作者名称", hidden = true)
    private String operatorName;
}
