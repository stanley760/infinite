package io.adana.infinite.system.infrastructure.persistence.po.dept;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.web.domain.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @author sakura
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Table(value = "t_dept", schema = "infinite")
@Schema(description = "部门信息")
public class DepartmentEntity extends BaseEntity<DepartmentEntity> {

    /** 部门名称 */
    @Schema(description = "部门名称")
    @Column("dept_name")
    private String deptName;

    /** 父级部门id */
    @Schema(description = "父级部门id", allowableValues = "一级部门为0")
    @Column("parent_id")
    private Long parentId;

    /** 父级部门名称 */
    @Schema(description = "父级部门名称")
    @Column("parent_name")
    private String parentName;

    /** 排序 */
    @Schema(description = "排序")
    @Column("sort")
    private Integer sortNum;

    /** 部门负责人名称 */
    @Schema(description = "部门负责人名称")
    @Column("leader_name")
    private String leaderName;

    /** 部门负责人id */
    @Schema(description = "部门负责人id")
    @Column("leader_id")
    private Long leaderId;

    /** 部门负责人工号 */
    @Schema(description = "部门负责人工号")
    @Column("leader_no")
    private String leaderNo;

    @Schema(description = "联系信息")
    @Column("connect_info")
    private String connectInfo;

    /**
     * 部门状态
     *
     * 枚举 {@link io.adana.infinite.framework.common.domain.enums.CommonStatusEnum}
     */
    @Schema(description = "部门状态")
    @Column("status")
    private Integer status;
}
