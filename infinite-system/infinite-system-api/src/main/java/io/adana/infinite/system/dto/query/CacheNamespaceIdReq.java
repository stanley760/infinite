package io.adana.infinite.system.dto.query;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/**
 * 命名空间审批操作请求（approve/disable/enable）。
 *
 * @author stanley
 */
@Data
@Schema(description = "命名空间审批操作请求")
public class CacheNamespaceIdReq implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "命名空间记录ID")
    @NotNull(message = "命名空间ID不能为空")
    private Long id;
}
