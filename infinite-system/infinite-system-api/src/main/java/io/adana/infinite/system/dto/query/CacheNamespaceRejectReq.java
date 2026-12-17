package io.adana.infinite.system.dto.query;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/**
 * 命名空间拒绝请求（需理由）。
 *
 * @author stanley
 */
@Data
@Schema(description = "命名空间拒绝请求")
public class CacheNamespaceRejectReq implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "命名空间记录ID")
    @NotNull(message = "命名空间ID不能为空")
    private Long id;

    @Schema(description = "拒绝理由")
    @NotEmpty(message = "拒绝理由不能为空")
    private String remark;
}
