package io.adana.infinite.system.dto.query;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 用户详情查询
 * <p>
 * CQRS查询端 - 用于查询单个用户详情
 * </p>
 */
@Data
@Schema(description = "用户详情查询")
public class UserDetailQuery implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "用户ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    public UserDetailQuery() {
    }

    public UserDetailQuery(Long userId) {
        this.userId = userId;
    }
}
