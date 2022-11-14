package io.adana.infinite.user.domain.po;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.adana.infinite.common.web.domain.po.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @author sakura
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("t_dept")
public class DepartmentEntity extends BaseEntity<DepartmentEntity> {

    private Long parentId;

    private String parentName;

    private String deptName;

    private Integer sortNum;

    private String leaderName;

    private Long leaderId;

    private String connectInfo;

    /**
     * 0: 停用； 1: 有效
     */
    private Integer status;
}
