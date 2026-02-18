package io.adana.infinite.framework.web.domain;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.core.activerecord.Model;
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
@EqualsAndHashCode(callSuper = true)
public class BaseEntity<T extends Model<T>> extends Model<T> {

    private static final long serialVersionUID = 4933533988518907212L;
    /**
     * the dateTime which generated the creator operated the record.
     */
    @Column(value = "create_time", onInsertValue = "now()")
    protected LocalDateTime createTime;
    /**
     * the identification of the creator.
     */
    @Column(value = "creator_id")
    protected Long creatorId;
    /**
     * the creator's name
     */
    @Column(value = "creator_name")
    protected String creatorName;
    /**
     * the dateTime which generated the updater update the record.
     */
    @Column(value = "update_time", onUpdateValue = "now()")
    protected LocalDateTime updateTime;
    /**
     * the identification of the updater.
     */
    @Column(value = "updater_id")
    protected Long updaterId;
    /**
     * the updater's name
     */
    @Column(value = "updater_name")
    protected String updaterName;

    /**
     * the primary key identification.
     * Uses custom distributed ID generator from infinite-spring-boot-starter-id module.
     */
    @Id(keyType = KeyType.Generator, value = "definedId")
    private Long id;
    /**
     * the flag which represents that is deleted.
     */
    @Column(value = "del_flag", isLogicDelete = true)
    private Integer delFlag;

}
