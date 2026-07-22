package io.adana.infinite.system.dto.query;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import lombok.Data;

/** 用户分页查询 */
@Data
@Schema(description = "用户分页查询")
public class UserPageQuery implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "页码", example = "1")
    private Integer pageNum = 1;

    @Schema(description = "每页大小", example = "10")
    private Integer pageSize = 10;

    @Schema(description = "用户名（模糊查询）")
    private String username;

    @Schema(description = "昵称（模糊查询）")
    private String nickName;

    @Schema(description = "手机号")
    private String mobile;

    @Schema(description = "状态 (0-禁用 1-启用 2-锁定)")
    private Integer status;

    @Schema(description = "部门ID")
    private Long deptId;
}
