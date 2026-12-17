package io.adana.infinite.framework.common.system.cache.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Data;

/**
 * 命名空间注册上报（节点启动/心跳）：新命名空间落为待审批，已存在的保留审批状态。
 *
 * @author stanley
 */
@Data
@Schema(description = "缓存命名空间注册上报")
public class CacheNamespaceRegisterDTO implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "应用名")
    @NotEmpty(message = "应用名不能为空")
    private String appName;

    @Schema(description = "命名空间清单（status 忽略）")
    private List<CacheNamespacePolicyDTO> namespaces;
}
