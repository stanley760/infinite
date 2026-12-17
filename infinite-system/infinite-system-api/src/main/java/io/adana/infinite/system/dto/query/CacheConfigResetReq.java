package io.adana.infinite.system.dto.query;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/**
 * 缓存参数覆盖重置请求：删除覆盖，回退注解/配置基线。
 *
 * @author stanley
 */
@Data
@Schema(description = "缓存参数覆盖重置请求")
public class CacheConfigResetReq implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "缓存实例记录ID")
    @NotNull(message = "实例ID不能为空")
    private Long instanceId;
}
