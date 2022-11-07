drop table if exists `t_user`;
drop table if exists `t_role`;
drop table if exists `t_permission`;
drop table if exists `t_resource`;
drop table if exists `t_user_role`;
drop table if exists `t_role_permission`;
drop table if exists `t_permission_resources`;


# 用户表
CREATE TABLE IF NOT EXISTS `t_user`
(
    `id`                   BIGINT(30) NOT NULL AUTO_INCREMENT COMMENT '用户id',
    `user_no`              VARCHAR(30) NOT NULL COMMENT '用户编号',
    `user_name`            VARCHAR(32)  DEFAULT NULL COMMENT '用户名',
    `nick_name`            VARCHAR(32)  DEFAULT NULL COMMENT '用户昵称',
    `password`             VARCHAR(255) DEFAULT NULL COMMENT '用户密码',
    `gender`               TINYINT(1) DEFAULT NULL COMMENT '用户性别：男：0；女：1',
    `avatar`               VARCHAR(255) DEFAULT NULL COMMENT '用户头像',
    `last_login_time`      DATETIME   DEFAULT NULL COMMENT '最近登录时间',
    `status`               TINYINT(1)   DEFAULT NULL COMMENT '用户状态：0：不可用；1：有效；2：已锁定',
    `ip_address`           VARCHAR(100)   DEFAULT NULL COMMENT '用户登录ip地址',
    `email`                VARCHAR(50)   DEFAULT NULL COMMENT '用户电子邮箱',
    `telPhone`             VARCHAR(11)   DEFAULT NULL COMMENT '用户电话号码',
    `detail_address`       VARCHAR(255)   DEFAULT NULL COMMENT '详情地址',
    `create_time`          DATETIME   DEFAULT NULL COMMENT '创建时间',
    `creator_id`           BIGINT DEFAULT NULL  COMMENT '创建用户id',
    `creator_name`         VARCHAR(32)  DEFAULT NULL COMMENT '创建用户名',
    `update_time`          DATETIME   DEFAULT NULL COMMENT '更新时间',
    `updater_id`           BIGINT DEFAULT NULL  COMMENT '更新用户id',
    `updater_name`         VARCHAR(32)  DEFAULT NULL COMMENT '更新用户名',
    `remark`               VARCHAR(255)   DEFAULT NULL COMMENT '描述信息',
    `del_flag`             TINYINT(1) DEFAULT NULL COMMENT '逻辑删除：无效：0；有效：1',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB
DEFAULT CHARSET = utf8 COMMENT '用户表';

# 角色表
CREATE TABLE IF NOT EXISTS `t_role`
(
    `id`                   BIGINT(30) NOT NULL AUTO_INCREMENT COMMENT '角色id',
    `role_name`            VARCHAR(50) DEFAULT NULL COMMENT '角色名称',
    `create_time`          DATETIME   DEFAULT NULL COMMENT '创建时间',
    `creator_id`           BIGINT DEFAULT NULL  COMMENT '创建用户id',
    `creator_name`         VARCHAR(32)  DEFAULT NULL COMMENT '创建用户名',
    `update_time`          DATETIME   DEFAULT NULL COMMENT '更新时间',
    `updater_id`           BIGINT DEFAULT NULL  COMMENT '更新用户id',
    `updater_name`         VARCHAR(32)  DEFAULT NULL COMMENT '更新用户名',
    `remark`               VARCHAR(255)   DEFAULT NULL COMMENT '描述信息',
    `del_flag`             TINYINT(1) DEFAULT NULL COMMENT '逻辑删除：无效：0；有效：1',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB
DEFAULT CHARSET = utf8 COMMENT '角色表';

# 权限表
CREATE TABLE IF NOT EXISTS `t_permission`
(
    `id`                   BIGINT(30) NOT NULL AUTO_INCREMENT COMMENT '权限id',
    `name`                 VARCHAR(32) DEFAULT NULL COMMENT '权限英文名',
    `create_time`          DATETIME   DEFAULT NULL COMMENT '创建时间',
    `creator_id`           BIGINT DEFAULT NULL  COMMENT '创建用户id',
    `creator_name`         VARCHAR(32)  DEFAULT NULL COMMENT '创建用户名',
    `update_time`          DATETIME   DEFAULT NULL COMMENT '更新时间',
    `updater_id`           BIGINT DEFAULT NULL  COMMENT '更新用户id',
    `updater_name`         VARCHAR(32)  DEFAULT NULL COMMENT '更新用户名',
    `remark`               VARCHAR(255)   DEFAULT NULL COMMENT '描述信息',
    `del_flag`             TINYINT(1) DEFAULT NULL COMMENT '逻辑删除：无效：0；有效：1',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB
DEFAULT CHARSET = utf8 COMMENT '权限表';

# 资源表
CREATE TABLE IF NOT EXISTS `t_resources`
(
    `id`                   BIGINT(30) NOT NULL AUTO_INCREMENT COMMENT '权限id',
    `name`                 VARCHAR(32) DEFAULT NULL COMMENT '权限中文名',
    `url`                  varchar(32) DEFAULT NULL COMMENT '接口地址',
    `creator_id`           BIGINT DEFAULT NULL  COMMENT '创建用户id',
    `creator_name`         VARCHAR(32)  DEFAULT NULL COMMENT '创建用户名',
    `update_time`          DATETIME   DEFAULT NULL COMMENT '更新时间',
    `updater_id`           BIGINT DEFAULT NULL  COMMENT '更新用户id',
    `updater_name`         VARCHAR(32)  DEFAULT NULL COMMENT '更新用户名',
    `remark`               VARCHAR(255)   DEFAULT NULL COMMENT '描述信息',
    `del_flag`             TINYINT(1) DEFAULT NULL COMMENT '逻辑删除：无效：0；有效：1',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB
DEFAULT CHARSET = utf8 COMMENT '资源表';


# 用户角色关联表 1->N
CREATE TABLE IF NOT EXISTS `t_user_role`
(
    `id`      BIGINT(30) NOT NULL AUTO_INCREMENT COMMENT '表id',
    `user_id` BIGINT(30) DEFAULT NULL COMMENT '用户id',
    `role_id` BIGINT(30) DEFAULT NULL COMMENT '角色id',
PRIMARY KEY (`id`)
) ENGINE = InnoDB
DEFAULT CHARSET = utf8 COMMENT '用户角色关联表';

# 用户角色权限关联表 M -> N
CREATE TABLE IF NOT EXISTS `t_role_permission`
(
    `id`            BIGINT(30) NOT NULL AUTO_INCREMENT COMMENT '表id',
    `role_id`       BIGINT(30) DEFAULT NULL COMMENT '角色id',
    `permission_id` BIGINT(30) DEFAULT NULL COMMENT '权限id',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB
DEFAULT CHARSET = utf8 COMMENT '用户角色-权限关联表';

# 用户权限-资源关联表 M -> N
CREATE TABLE IF NOT EXISTS `t_permission_resources`
(
    `id`            BIGINT(30) NOT NULL AUTO_INCREMENT COMMENT '表id',
    `permission_id` BIGINT(30) DEFAULT NULL COMMENT '权限id',
    `resources_id`  BIGINT(30) DEFAULT NULL COMMENT '资源id',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB
DEFAULT CHARSET = utf8 COMMENT '用户权限-资源关联表';


