package io.adana.infinite.framework.common.system.cache.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/**
 * 缓存的方法级注解声明信息（静态元数据）。
 *
 * @author stanley
 */
@Data
@Schema(description = "缓存方法声明")
public class CacheMethodDeclareDTO implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "声明方法（类名#方法名）")
    private String method;

    @Schema(description = "key 表达式")
    private String keyExpression;

    @Schema(description = "缓存条件表达式")
    private String condition;

    @Schema(description = "注解过期时间（按 timeUnit 换算后的毫秒，未指定为 null）")
    private Long expireMs;

    @Schema(description = "缓存类型：LOCAL/REMOTE/MIXED")
    private String cacheType;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "是否缓存 null 值")
    private Boolean cacheNullValue;
}
