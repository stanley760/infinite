package io.adana.infinite.common.web.domain.po;

import cn.org.atool.fluent.mybatis.annotation.TableField;
import cn.org.atool.fluent.mybatis.base.RichEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * @author sakura
 * @description: <pre>
 *      the basic entity which is used as a parent class
 *  </pre>
 * @date 2020-10-21 10:33
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BaseEntity extends RichEntity {

    private static final long serialVersionUID = 4933533988518907212L;
    /**
     * the dateTime which generated the creator operated the record.
     */
    @TableField(value = "create_time", insert = "now()")
    protected LocalDateTime createTime;

    /**
     * the identification of the creator.
     */
    @TableField("creator_id")
    protected Long creatorId;

    /**
     * the creator's name
     */
    @TableField("creator_name")
    protected String creatorName;

    /**
     * the department's identification which is the creator.
     */
    @TableField("creator_dept_id")
    protected Long creatorDeptId;

    /**
     * the dateTime which generated the updater update the record.
     */
    @TableField(value = "update_time", update = "now()")
    protected LocalDateTime updateTime;

    /**
     * the identification of the updater.
     */
    @TableField("updater_id")
    protected Long updaterId;

    /**
     * the updater's name
     */
    @TableField("updater_name")
    protected String updaterName;

    /**
     * the department's identification which is the updater.
     */
    @TableField("updater_dept_id")
    protected Long updaterDeptId;

    /**
     * the detail description of the record
     */
    @TableField("remark")
    private String remark;
    /**
     * the flag which represents that is deleted.
     */
    @TableField("del_flag")
    private Integer delFlag;

}
