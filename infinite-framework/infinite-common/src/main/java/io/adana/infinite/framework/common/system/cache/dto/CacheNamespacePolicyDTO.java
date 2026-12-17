package io.adana.infinite.framework.common.system.cache.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/**
 * 缓存命名空间审批策略（P3）。审批粒度为命名空间 group+name，非具体 key。
 *
 * @author stanley
 */
@Data
@Schema(description = "缓存命名空间审批策略")
public class CacheNamespacePolicyDTO implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "缓存组")
    @NotEmpty(message = "缓存组不能为空")
    private String group;

    @Schema(description = "缓存名称")
    @NotEmpty(message = "缓存名称不能为空")
    private String cacheName;

    /** 0-待审批 1-已批准 2-已拒绝 3-已禁用；注册上报时为 null */
    @Schema(description = "审批状态：0待审批 1已批准 2已拒绝 3已禁用")
    private Integer status;
}
