package io.adana.infinite.system.dto.query;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 简单用户列表查询（用于下拉选项）
 * <p>
 * 只返回启用的用户基本信息
 * </p>
 */
@Data
@Schema(description = "简单用户列表查询")
public class UserSimpleQuery implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "部门ID，用于筛选指定部门的用户")
    private Long deptId;

    @Schema(description = "状态筛选，默认只返回启用状态的用户")
    private Integer status = 1; // 默认启用状态
}
