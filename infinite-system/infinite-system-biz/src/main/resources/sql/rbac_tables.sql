-- ========================================================================
-- RBAC 数据库表结构设计
-- 基于 yudao-cloud 项目的表结构，结合 infinite 项目架构
-- ========================================================================

USE infinite;

-- ========================================================================
-- 部门表 (t_dept)
-- ========================================================================
DROP TABLE IF EXISTS `t_dept`;
CREATE TABLE `t_dept` (
  `id`              BIGINT       NOT NULL              COMMENT '部门ID',
  `name`            VARCHAR(30)  NOT NULL DEFAULT ''   COMMENT '部门名称',
  `parent_id`       BIGINT       NOT NULL DEFAULT 0    COMMENT '父部门ID',
  `sort`            INT          NOT NULL DEFAULT 0    COMMENT '显示顺序',
  `leader_user_id`  BIGINT       DEFAULT NULL          COMMENT '负责人用户ID',
  `phone`           VARCHAR(11)  DEFAULT NULL          COMMENT '联系电话',
  `email`           VARCHAR(50)  DEFAULT NULL          COMMENT '邮箱',
  `status`          TINYINT      NOT NULL DEFAULT 1    COMMENT '部门状态：0-禁用，1-启用',
  `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id`      BIGINT       DEFAULT NULL          COMMENT '创建者ID',
  `creator_name`    VARCHAR(64)  DEFAULT ''            COMMENT '创建者名称',
  `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id`      BIGINT       DEFAULT NULL          COMMENT '更新者ID',
  `updater_name`    VARCHAR(64)  DEFAULT ''            COMMENT '更新者名称',
  `del_flag`        TINYINT      NOT NULL DEFAULT 0    COMMENT '删除标志：0-未删除，1-已删除',
  `tenant_id`       BIGINT       NOT NULL DEFAULT 0    COMMENT '租户编号',
  PRIMARY KEY (`id`),
  KEY `idx_parent_id` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='部门表';

-- ========================================================================
-- 岗位表 (t_post)
-- ========================================================================
DROP TABLE IF EXISTS `t_post`;
CREATE TABLE `t_post` (
  `id`              BIGINT       NOT NULL              COMMENT '岗位ID',
  `code`            VARCHAR(64)  NOT NULL              COMMENT '岗位编码',
  `name`            VARCHAR(50)  NOT NULL              COMMENT '岗位名称',
  `sort`            INT          NOT NULL DEFAULT 0    COMMENT '显示顺序',
  `status`          TINYINT      NOT NULL DEFAULT 1    COMMENT '岗位状态：0-禁用，1-启用',
  `remark`          VARCHAR(500) DEFAULT NULL          COMMENT '备注',
  `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id`      BIGINT       DEFAULT NULL          COMMENT '创建者ID',
  `creator_name`    VARCHAR(64)  DEFAULT ''            COMMENT '创建者名称',
  `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id`      BIGINT       DEFAULT NULL          COMMENT '更新者ID',
  `updater_name`    VARCHAR(64)  DEFAULT ''            COMMENT '更新者名称',
  `del_flag`        TINYINT      NOT NULL DEFAULT 0    COMMENT '删除标志：0-未删除，1-已删除',
  `tenant_id`       BIGINT       NOT NULL DEFAULT 0    COMMENT '租户编号',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='岗位表';

-- ========================================================================
-- 角色表 (t_role)
-- ========================================================================
DROP TABLE IF EXISTS `t_role`;
CREATE TABLE `t_role` (
  `id`                   BIGINT       NOT NULL              COMMENT '角色ID',
  `name`                 VARCHAR(30)  NOT NULL              COMMENT '角色名称',
  `code`                 VARCHAR(100) NOT NULL              COMMENT '角色编码',
  `sort`                 INT          NOT NULL DEFAULT 0    COMMENT '显示顺序',
  `data_scope`           TINYINT      NOT NULL DEFAULT 1    COMMENT '数据范围：1-本人可见，2-本部门及以下，3-本部门，4-自定义，5-全部数据',
  `data_scope_dept_ids`  VARCHAR(500) NOT NULL DEFAULT ''   COMMENT '数据范围(指定部门ID列表，JSON格式)',
  `status`               TINYINT      NOT NULL DEFAULT 1    COMMENT '角色状态：0-禁用，1-启用',
  `type`                 TINYINT      NOT NULL DEFAULT 2    COMMENT '角色类型：1-系统内置，2-自定义',
  `remark`               VARCHAR(500) DEFAULT NULL          COMMENT '备注',
  `create_time`          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id`           BIGINT       DEFAULT NULL          COMMENT '创建者ID',
  `creator_name`         VARCHAR(64)  DEFAULT ''            COMMENT '创建者名称',
  `update_time`          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id`           BIGINT       DEFAULT NULL          COMMENT '更新者ID',
  `updater_name`         VARCHAR(64)  DEFAULT ''            COMMENT '更新者名称',
  `del_flag`             TINYINT      NOT NULL DEFAULT 0    COMMENT '删除标志：0-未删除，1-已删除',
  `tenant_id`            BIGINT       NOT NULL DEFAULT 0    COMMENT '租户编号',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色表';

-- ========================================================================
-- 菜单表 (t_menu)
-- ========================================================================
DROP TABLE IF EXISTS `t_menu`;
CREATE TABLE `t_menu` (
  `id`              BIGINT       NOT NULL              COMMENT '菜单ID',
  `name`            VARCHAR(50)  NOT NULL              COMMENT '菜单名称',
  `permission`      VARCHAR(100) NOT NULL DEFAULT ''   COMMENT '权限标识',
  `type`            TINYINT      NOT NULL              COMMENT '菜单类型：0-目录，1-菜单，2-按钮',
  `sort`            INT          NOT NULL DEFAULT 0    COMMENT '显示顺序',
  `parent_id`       BIGINT       NOT NULL DEFAULT 0    COMMENT '父菜单ID',
  `path`            VARCHAR(200) DEFAULT ''            COMMENT '路由地址',
  `icon`            VARCHAR(100) DEFAULT '#'           COMMENT '菜单图标',
  `component`       VARCHAR(255) DEFAULT NULL          COMMENT '组件路径',
  `component_name`  VARCHAR(255) DEFAULT NULL          COMMENT '组件名称',
  `status`          TINYINT      NOT NULL DEFAULT 1    COMMENT '菜单状态：0-停用，1-正常',
  `visible`         TINYINT      NOT NULL DEFAULT 1    COMMENT '是否可见：0-隐藏，1-显示',
  `keep_alive`      TINYINT      NOT NULL DEFAULT 1    COMMENT '是否缓存：0-不缓存，1-缓存',
  `always_show`     TINYINT      NOT NULL DEFAULT 1    COMMENT '是否总是显示：0-否，1-是',
  `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id`      BIGINT       DEFAULT NULL          COMMENT '创建者ID',
  `creator_name`    VARCHAR(64)  DEFAULT ''            COMMENT '创建者名称',
  `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id`      BIGINT       DEFAULT NULL          COMMENT '更新者ID',
  `updater_name`    VARCHAR(64)  DEFAULT ''            COMMENT '更新者名称',
  `del_flag`        TINYINT      NOT NULL DEFAULT 0    COMMENT '删除标志：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_parent_id` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜单权限表';

-- ========================================================================
-- 用户表 (t_sys_user)
-- ========================================================================
DROP TABLE IF EXISTS `t_sys_user`;
CREATE TABLE `t_sys_user` (
  `id`              BIGINT       NOT NULL              COMMENT '用户ID',
  `username`        VARCHAR(30)  NOT NULL              COMMENT '用户账号',
  `password`        VARCHAR(100) NOT NULL DEFAULT ''   COMMENT '密码',
  `nickname`        VARCHAR(30)  NOT NULL              COMMENT '用户昵称',
  `remark`          VARCHAR(500) DEFAULT NULL          COMMENT '备注',
  `dept_id`         BIGINT       DEFAULT NULL          COMMENT '部门ID',
  `post_ids`        VARCHAR(255) DEFAULT NULL          COMMENT '岗位编号列表(JSON)',
  `email`           VARCHAR(50)  DEFAULT ''            COMMENT '邮箱',
  `mobile`          VARCHAR(11)  DEFAULT ''            COMMENT '手机号码',
  `sex`             TINYINT      DEFAULT 0             COMMENT '性别：0-男，1-女',
  `avatar`          VARCHAR(100) DEFAULT ''            COMMENT '头像地址',
  `status`          TINYINT      NOT NULL DEFAULT 1    COMMENT '帐号状态：0-禁用，1-启用，2-锁定',
  `login_ip`        VARCHAR(50)  DEFAULT ''            COMMENT '最后登录IP',
  `login_date`      DATETIME     DEFAULT NULL          COMMENT '最后登录时间',
  `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id`      BIGINT       DEFAULT NULL          COMMENT '创建者ID',
  `creator_name`    VARCHAR(64)  DEFAULT ''            COMMENT '创建者名称',
  `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id`      BIGINT       DEFAULT NULL          COMMENT '更新者ID',
  `updater_name`    VARCHAR(64)  DEFAULT ''            COMMENT '更新者名称',
  `del_flag`        TINYINT      NOT NULL DEFAULT 0    COMMENT '删除标志：0-未删除，1-已删除',
  `tenant_id`       BIGINT       NOT NULL DEFAULT 0    COMMENT '租户编号',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户信息表';

-- ----------------------------
-- Table structure for system_user_post
-- ----------------------------
DROP TABLE IF EXISTS `t_sys_user_post`;
CREATE TABLE `system_user_post`  (
  `id`             BIGINT         NOT NULL AUTO_INCREMENT                                           COMMENT 'id',
  `user_id`        BIGINT         NOT NULL DEFAULT 0                                                COMMENT '用户ID',
  `post_id`        BIGINT         NOT NULL DEFAULT 0                                                COMMENT '岗位ID',
  `creator`        VARCHAR(64)    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT ''  COMMENT '创建者',
  `create_time`    DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP                                COMMENT '创建时间',
  `updater`        VARCHAR(64)    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT ''  COMMENT '更新者',
  `update_time`    DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP    COMMENT '更新时间',
  `deleted`        BIT(1)         NOT NULL DEFAULT b'0'                                             COMMENT '是否删除',
  `tenant_id`      BIGINT         NOT NULL DEFAULT 0                                                COMMENT '租户编号',
PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 130 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户岗位表';


-- ========================================================================
-- 用户角色关联表 (t_user_role)
-- ========================================================================
DROP TABLE IF EXISTS `t_user_role`;
CREATE TABLE `t_user_role` (
  `id`              BIGINT       NOT NULL              COMMENT '关联ID',
  `user_id`         BIGINT       NOT NULL              COMMENT '用户ID',
  `role_id`         BIGINT       NOT NULL              COMMENT '角色ID',
  `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id`      BIGINT       DEFAULT NULL          COMMENT '创建者ID',
  `creator_name`    VARCHAR(64)  DEFAULT ''            COMMENT '创建者名称',
  `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id`      BIGINT       DEFAULT NULL          COMMENT '更新者ID',
  `updater_name`    VARCHAR(64)  DEFAULT ''            COMMENT '更新者名称',
  `del_flag`        TINYINT      NOT NULL DEFAULT 0    COMMENT '删除标志：0-未删除，1-已删除',
  `tenant_id`       BIGINT       NOT NULL DEFAULT 0    COMMENT '租户编号',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`, `role_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_role_id` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户角色关联表';

-- ========================================================================
-- 角色菜单关联表 (t_role_menu)
-- ========================================================================
DROP TABLE IF EXISTS `t_role_menu`;
CREATE TABLE `t_role_menu` (
  `id`              BIGINT       NOT NULL              COMMENT '关联ID',
  `role_id`         BIGINT       NOT NULL              COMMENT '角色ID',
  `menu_id`         BIGINT       NOT NULL              COMMENT '菜单ID',
  `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id`      BIGINT       DEFAULT NULL          COMMENT '创建者ID',
  `creator_name`    VARCHAR(64)  DEFAULT ''            COMMENT '创建者名称',
  `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id`      BIGINT       DEFAULT NULL          COMMENT '更新者ID',
  `updater_name`    VARCHAR(64)  DEFAULT ''            COMMENT '更新者名称',
  `del_flag`        TINYINT      NOT NULL DEFAULT 0    COMMENT '删除标志：0-未删除，1-已删除',
  `tenant_id`       BIGINT       NOT NULL DEFAULT 0    COMMENT '租户编号',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_menu` (`role_id`, `menu_id`),
  KEY `idx_role_id` (`role_id`),
  KEY `idx_menu_id` (`menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色菜单关联表';

-- ========================================================================
-- 文件信息表
-- ========================================================================
CREATE TABLE `t_file_info` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '文件ID',
  `file_name`       VARCHAR(255) NOT NULL                COMMENT '原始文件名',
  `file_path`       VARCHAR(512) NOT NULL                COMMENT '存储路径',
  `file_size`       BIGINT       NOT NULL DEFAULT 0      COMMENT '文件大小(字节)',
  `file_ext`        VARCHAR(32)  DEFAULT NULL            COMMENT '文件扩展名',
  `md5`             VARCHAR(64)  DEFAULT NULL            COMMENT '文件MD5',
  `status`          TINYINT      NOT NULL DEFAULT 0      COMMENT '状态(0启用 1禁用)',
  `creator_id`      BIGINT       DEFAULT NULL            COMMENT '创建者ID',
  `creator_name`    VARCHAR(64)  DEFAULT ''              COMMENT '创建者名称',
  `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater_id`      BIGINT       DEFAULT NULL            COMMENT '更新者ID',
  `updater_name`    VARCHAR(64)  DEFAULT ''              COMMENT '更新者名称',
  `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `del_flag`        TINYINT      NOT NULL DEFAULT 0      COMMENT '删除标志：0-未删除，1-已删除',
  `tenant_id`       BIGINT       NOT NULL DEFAULT 0      COMMENT '租户编号',
  PRIMARY KEY (`id`),
  KEY `idx_md5` (`md5`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文件信息表';
