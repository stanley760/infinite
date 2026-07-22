package io.adana.infinite.system.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 角色分页响应对象 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "角色分页响应对象")
public class RolePageResponse implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "页码")
    private Integer pageNum;

    @Schema(description = "每页大小")
    private Integer pageSize;

    @Schema(description = "总记录数")
    private Long total;

    @Schema(description = "总页数")
    private Integer pages;

    @Schema(description = "数据列表")
    private List<RoleResponse> records;
}
