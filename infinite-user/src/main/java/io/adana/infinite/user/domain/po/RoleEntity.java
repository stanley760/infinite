package io.adana.infinite.user.domain.po;

import cn.org.atool.fluent.mybatis.annotation.FluentMybatis;
import cn.org.atool.fluent.mybatis.annotation.TableField;
import cn.org.atool.fluent.mybatis.annotation.TableId;
import cn.org.atool.fluent.mybatis.base.RichEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author sakura
 * @date 2020/8/6 17:41
 * @description <pre>
 *     the entity of role
 * </pre>
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@FluentMybatis(table = "t_role", schema = "infinite")
public class RoleEntity extends RichEntity {

    @TableId
    private Long id;

    @TableField("role_name")
    private String roleName;

    /**
     * all permissions of which the role belongs.
     */
    private List<PermissionEntity> permissions;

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
     * the flag which represents that is deleted.
     */
    @TableField("del_flag")
    private Integer delFlag;
}
