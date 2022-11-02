package io.adana.infinite.user.domain.po;

import cn.org.atool.fluent.mybatis.annotation.FluentMybatis;
import cn.org.atool.fluent.mybatis.annotation.TableField;
import cn.org.atool.fluent.mybatis.annotation.TableId;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @author ywb
 * @version 1.0
 * @description
 * @date 2020/12/7 18:46
 */
@Data
@FluentMybatis(table = "user_token")
public class UserToken implements Serializable {

    @TableId()
    private Long id;

    @TableField(value = "user_id")
    private Long userId;

    @TableField("token")
    private String token;

    @TableField("expire_time")
    private LocalDateTime expireTime;

    @TableField("update_time")
    private LocalDateTime updateTime;
}
