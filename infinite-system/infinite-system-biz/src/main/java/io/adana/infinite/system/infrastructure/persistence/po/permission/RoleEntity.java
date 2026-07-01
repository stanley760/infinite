package io.adana.infinite.system.infrastructure.persistence.po.permission;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import com.mybatisflex.core.handler.JacksonTypeHandler;
import io.adana.infinite.framework.web.domain.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.util.Set;

/**
 * 角色实体类
 *
 * <p>系统中的角色定义，支持数据权限控制和角色层级
 *
 * @author sakura
 * @date 2020/8/6 17:41
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_role", schema = "infinite")
@Schema(description = "角色实体")
public class RoleEntity extends BaseEntity<RoleEntity> {

    /**
     * 角色名称
     */
    private String name;
    /**
     * 角色标识
     *
     * 枚举
     */
    private String code;
    /**
     * 角色排序
     */
    private Integer sort;
    /**
     * 角色状态
     *
     * 枚举 {@link io.adana.infinite.common.domain.enums.CommonStatusEnum}
     */
    private Integer status;
    /**
     * 角色类型
     *
     * 枚举 {@link io.adana.infinite.system.dto.enums.RoleTypeEnum}
     */
    private Integer type;
    /**
     * 备注
     */
    private String remark;

    /**
     * 数据范围
     *
     * 枚举 {@link io.adana.infinite.system.dto.enums.DataScopeEnum}
     */
    private Integer dataScope;
    /**
     * 数据范围(指定部门数组)
     *
     * 适用于 {@link #dataScope} 的值为 {@link io.adana.infinite.system.dto.enums.DataScopeEnum#DEPT_CUSTOM} 时
     */
    @Column(typeHandler = JacksonTypeHandler.class)
    private Set<Long> dataScopeDeptIds;
}
