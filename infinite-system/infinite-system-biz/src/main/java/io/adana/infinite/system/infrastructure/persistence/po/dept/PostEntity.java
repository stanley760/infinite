package io.adana.infinite.system.infrastructure.persistence.po.dept;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.web.domain.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @author stanley
 * @version 1.0
 * @description 岗位信息
 * @date 2026-06-30 16:50
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Table(value = "t_post", schema = "infinite")
@Schema(description = "岗位信息")
public class PostEntity extends BaseEntity<PostEntity> {

    @Schema(description = "岗位名称")
    @Column("name")
    private String name;

    @Schema(description = "岗位编码")
    @Column("code")
    private String code;

    @Schema(description = "岗位排序")
    @Column("sort")
    private Integer sort;
    /**
     * 状态
     *
     * 枚举 {@link io.adana.infinite.framework.common.domain.enums.CommonStatusEnum}
     */
    @Schema(description = "状态")
    @Column("status")
    private Integer status;
    /**
     * 备注
     */
    @Schema(description = "备注")
    @Column("remark")
    private String remark;
}
