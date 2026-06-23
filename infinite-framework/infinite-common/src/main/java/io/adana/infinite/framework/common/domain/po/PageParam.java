package io.adana.infinite.framework.common.domain.po;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import lombok.Data;

/**
 * @author sakura
 * @description: 分页传入参数
 * @date 2022-11-29 17:15
 * @version 1.0
 */
@Data
@Schema(description = "分页传入参数")
public class PageParam implements Serializable {

    @Schema(description = "页码, 默认为1", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "页码不能为空")
    @Min(value = 1, message = "页码不能小于1")
    private int page = 1;

    @Schema(
            description = "每页数量，默认为10条",
            requiredMode = Schema.RequiredMode.REQUIRED,
            example = "10")
    @NotNull(message = "每页数量不能为空")
    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 1000, message = "每页数量不能大于1000")
    private int size = 10;
}
