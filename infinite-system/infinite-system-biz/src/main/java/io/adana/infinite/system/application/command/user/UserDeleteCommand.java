package io.adana.infinite.system.application.command.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 删除用户命令
 *
 * <p>CQRS命令端 - 用于删除用户
 *
 * @author stanley
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "删除用户命令")
public class UserDeleteCommand implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "用户ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @Schema(description = "用户ID列表（批量删除）")
    private List<Long> userIds;

    @Schema(description = "操作者ID", hidden = true)
    private Long operatorId;

    @Schema(description = "操作者名称", hidden = true)
    private String operatorName;

    public UserDeleteCommand(Long userId, Long operatorId, String operatorName) {
        this.userId = userId;
        this.operatorId = operatorId;
        this.operatorName = operatorName;
    }
}
