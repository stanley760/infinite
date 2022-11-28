drop table if exists `t_user`;
drop table if exists `t_role`;
drop table if exists `t_menu`;
drop table if exists `t_dept`;
drop table if exists `t_dictionary`;
drop table if exists `t_user_role`;
drop table if exists `t_role_menu`;
drop table if exists `t_user_dept`;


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
    `del_flag`             TINYINT(1) DEFAULT NULL COMMENT '逻辑删除：无效：0；有效：1',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB
DEFAULT CHARSET = utf8 COMMENT '用户表';

# 角色表
CREATE TABLE IF NOT EXISTS `t_role`
(
    `id`                   BIGINT(30) NOT NULL AUTO_INCREMENT COMMENT '角色id',
    `role_code`            VARCHAR(50) DEFAULT NULL COMMENT '角色编码',
    `role_name`            VARCHAR(50) DEFAULT NULL COMMENT '角色名称',
    `data_scope`           VARCHAR(100) DEFAULT NULL COMMENT '数据范围',
    `sort`                 smallint(5) DEFAULT NULL COMMENT '角色排序',
    `create_time`          DATETIME   DEFAULT NULL COMMENT '创建时间',
    `creator_id`           BIGINT DEFAULT NULL  COMMENT '创建用户id',
    `creator_name`         VARCHAR(32)  DEFAULT NULL COMMENT '创建用户名',
    `update_time`          DATETIME   DEFAULT NULL COMMENT '更新时间',
    `updater_id`           BIGINT DEFAULT NULL  COMMENT '更新用户id',
    `updater_name`         VARCHAR(32)  DEFAULT NULL COMMENT '更新用户名',
    `description`          VARCHAR(255)   DEFAULT NULL COMMENT '描述信息',
    `del_flag`             TINYINT(1) DEFAULT NULL COMMENT '逻辑删除：无效：0；有效：1',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB
DEFAULT CHARSET = utf8 COMMENT '角色表';

# 菜单表
CREATE TABLE IF NOT EXISTS `t_menu`
(
    `id`                   BIGINT(30) NOT NULL AUTO_INCREMENT COMMENT '菜单id',
    `menu_name`            VARCHAR(32) DEFAULT NULL COMMENT '菜单名称',
    `parentId`             BIGINT(30) DEFAULT NULL AUTO_INCREMENT COMMENT '父级菜单id',
    `parent_name`          VARCHAR(32) DEFAULT NULL COMMENT '父级菜单名称',
    `sort`                 SMALLINT(5) DEFAULT NULL COMMENT '角色排序',
    `url`                  VARCHAR(100) DEFAULT NULL COMMENT '菜单url',
    `perms`                VARCHAR(100) DEFAULT NULL COMMENT '授权标识',
    `type`                 TINYINT(1) DEFAULT NULL COMMENT '菜单类型 0:目录; 1:菜单; 2:按钮',
    `icon`                 VARCHAR(200) DEFAULT NULL COMMENT '菜单图标',
    `visible`              TINYINT(1) DEFAULT NULL COMMENT '是否可见 0:隐藏; 1: 显示;',
    `create_time`          DATETIME   DEFAULT NULL COMMENT '创建时间',
    `creator_id`           BIGINT DEFAULT NULL  COMMENT '创建用户id',
    `creator_name`         VARCHAR(32)  DEFAULT NULL COMMENT '创建用户名',
    `update_time`          DATETIME   DEFAULT NULL COMMENT '更新时间',
    `updater_id`           BIGINT DEFAULT NULL  COMMENT '更新用户id',
    `updater_name`         VARCHAR(32)  DEFAULT NULL COMMENT '更新用户名',
    `del_flag`             TINYINT(1) DEFAULT NULL COMMENT '逻辑删除：无效：0；有效：1',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB
DEFAULT CHARSET = utf8 COMMENT '菜单表';

# 部门表
CREATE TABLE IF NOT EXISTS `t_dept`
(
    `id`                   BIGINT(30) NOT NULL AUTO_INCREMENT COMMENT '部门id',
    `parent_id`            BIGINT(30) DEFAULT NULL AUTO_INCREMENT COMMENT '父级部门id',
    `parent_name`          VARCHAR(32) DEFAULT NULL COMMENT '父级部门名称',
    `dept_name`            VARCHAR(32) DEFAULT NULL COMMENT '部门中文名',
    `dept_no`              VARCHAR(32) DEFAULT NULL COMMENT '部门编号',
    `sort`                 SMALLINT(5) DEFAULT NULL COMMENT '排序',
    `leader_id`            BIGINT DEFAULT NULL  COMMENT '部门负责人id',
    `leader_name`          VARCHAR(32)  DEFAULT NULL COMMENT '部门负责人名称',
    `leader_no`            VARCHAR(32)  DEFAULT NULL COMMENT '部门负责人工号',
    `connect_info`         VARCHAR(32)  DEFAULT NULL COMMENT '联系信息',
    `creator_id`           BIGINT DEFAULT NULL  COMMENT '创建用户id',
    `creator_name`         VARCHAR(32)  DEFAULT NULL COMMENT '创建用户名',
    `update_time`          DATETIME   DEFAULT NULL COMMENT '更新时间',
    `updater_id`           BIGINT DEFAULT NULL  COMMENT '更新用户id',
    `updater_name`         VARCHAR(32)  DEFAULT NULL COMMENT '更新用户名',
    `del_flag`             TINYINT(1) DEFAULT NULL COMMENT '逻辑删除：无效：0；有效：1',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB
DEFAULT CHARSET = utf8 COMMENT '部门表';


# 用户角色关联表 1->N
CREATE TABLE IF NOT EXISTS `t_user_role`
(
    `id`                   BIGINT(30) NOT NULL AUTO_INCREMENT COMMENT '表id',
    `user_id`              BIGINT(30) DEFAULT NULL COMMENT '用户id',
    `role_id`              BIGINT(30) DEFAULT NULL COMMENT '角色id',
    `creator_id`           BIGINT DEFAULT NULL  COMMENT '创建用户id',
    `creator_name`         VARCHAR(32)  DEFAULT NULL COMMENT '创建用户名',
    `update_time`          DATETIME   DEFAULT NULL COMMENT '更新时间',
    `updater_id`           BIGINT DEFAULT NULL  COMMENT '更新用户id',
    `updater_name`         VARCHAR(32)  DEFAULT NULL COMMENT '更新用户名',
    `del_flag`             TINYINT(1) DEFAULT NULL COMMENT '逻辑删除：无效：0；有效：1',
PRIMARY KEY (`id`)
) ENGINE = InnoDB
DEFAULT CHARSET = utf8 COMMENT '用户角色关联表';

# 角色菜单关联表 N -> N
CREATE TABLE IF NOT EXISTS `t_role_menu`
(
    `id`                    BIGINT(30) NOT NULL AUTO_INCREMENT COMMENT '表id',
    `role_id`               BIGINT(30) DEFAULT NULL COMMENT '角色id',
    `menu_id`               BIGINT(30) DEFAULT NULL COMMENT '菜单id',
    `creator_id`            BIGINT DEFAULT NULL  COMMENT '创建用户id',
    `creator_name`          VARCHAR(32)  DEFAULT NULL COMMENT '创建用户名',
    `update_time`           DATETIME   DEFAULT NULL COMMENT '更新时间',
    `updater_id`            BIGINT DEFAULT NULL  COMMENT '更新用户id',
    `updater_name`          VARCHAR(32)  DEFAULT NULL COMMENT '更新用户名',
    `del_flag`              TINYINT(1) DEFAULT NULL COMMENT '逻辑删除：无效：0；有效：1',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB
DEFAULT CHARSET = utf8 COMMENT '角色-菜单关联表';

CREATE TABLE IF NOT EXISTS `t_user_dept`

# 用户-部门关联表 N -> 1
CREATE TABLE IF NOT EXISTS `t_permission_resources`
(
    `id`                    BIGINT(30) NOT NULL AUTO_INCREMENT COMMENT '表id',
    `user_id`               BIGINT(30) DEFAULT NULL COMMENT '用户id',
    `dept_id`               BIGINT(30) DEFAULT NULL COMMENT '部门id',
    `creator_id`            BIGINT DEFAULT NULL  COMMENT '创建用户id',
    `creator_name`          VARCHAR(32)  DEFAULT NULL COMMENT '创建用户名',
    `update_time`           DATETIME   DEFAULT NULL COMMENT '更新时间',
    `updater_id`            BIGINT DEFAULT NULL  COMMENT '更新用户id',
    `updater_name`          VARCHAR(32)  DEFAULT NULL COMMENT '更新用户名',
    `del_flag`              TINYINT(1) DEFAULT NULL COMMENT '逻辑删除：无效：0；有效：1',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB
DEFAULT CHARSET = utf8 COMMENT '用户-部门关联表';
