package io.adana.infinite.user.domain.po;

import cn.org.atool.fluent.mybatis.annotation.FluentMybatis;
import cn.org.atool.fluent.mybatis.annotation.TableField;
import cn.org.atool.fluent.mybatis.annotation.TableId;
import cn.org.atool.fluent.mybatis.base.RichEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotBlank;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @author sakura
 * @date 2020/8/6 17:59
 * @description <pre>
 *     the entity of menu
 * </pre>
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@FluentMybatis(table = "t_resource", schema = "infinite")
public class ResourceEntity extends RichEntity {

    @TableId
    private Long id;

    /**
     * the menu name.
     */
    @TableField("name")
    @NotBlank(message = "菜单名称不能为空")
    private String name;
    /**
     * the menu's icon.
     */
    @JsonIgnore
    @TableField("url")
    private String url;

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

    /**
     * the permission which need to access some interface address.
     */
    private List<PermissionEntity> permissions;
}
