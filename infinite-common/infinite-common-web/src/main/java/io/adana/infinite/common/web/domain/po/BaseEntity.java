package io.adana.infinite.common.web.domain.po;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import lombok.*;

import java.time.LocalDateTime;

/**
 * @author sakura
 * @description: <pre>
 *      the basic entity which is used as a parent class
 *  </pre>
 * @date 2020-10-21 10:33
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class BaseEntity<T extends Model<?>> extends Model<T> {

    private static final long serialVersionUID = 4933533988518907212L;

    @TableId
    private Long id;

    /**
     * the dateTime which generated the creator operated the record.
     */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    protected LocalDateTime createTime;

    /**
     * the identification of the creator.
     */
    @TableField(value = "creator_id", fill = FieldFill.INSERT)
    protected Long creatorId;

    /**
     * the creator's name
     */
    @TableField(value = "creator_name", fill = FieldFill.INSERT)
    protected String creatorName;

    /**
     * the dateTime which generated the updater update the record.
     */
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    protected LocalDateTime updateTime;

    /**
     * the identification of the updater.
     */
    @TableField(value = "updater_id", fill = FieldFill.UPDATE)
    protected Long updaterId;

    /**
     * the updater's name
     */
    @TableField(value = "updater_name", fill = FieldFill.UPDATE)
    protected String updaterName;

    /**
     * the flag which represents that is deleted.
     */
    @TableField("del_flag")
    @TableLogic
    private Integer delFlag;

}
