-- ========================================================================
-- RBAC 数据库表结构设计
-- 基于 yudao-cloud 项目的设计理念，结合 infinite-system 项目的架构
-- ========================================================================

-- 创建数据库（如果不存在）
-- CREATE DATABASE IF NOT EXISTS infinite DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE infinite;

-- ========================================================================
-- 用户表 (t_user)
-- ========================================================================
DROP TABLE IF EXISTS `t_user`;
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
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_no` (`user_no`),
    UNIQUE KEY `uk_user_name` (`user_name`),
    KEY `idx_email` (`email`),
    KEY `idx_telephone` (`telephone`),
    KEY `idx_status` (`status`)
    ) ENGINE = InnoDB
    DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT '用户表';
-- ========================================================================
-- 角色表 (t_role)
-- ========================================================================
DROP TABLE IF EXISTS `t_role`;
CREATE TABLE `t_role` (
  `id` bigint NOT NULL COMMENT '角色ID',
  `role_code` varchar(50) NOT NULL COMMENT '角色编码',
  `role_name` varchar(100) NOT NULL COMMENT '角色名称',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '角色状态：0-禁用，1-启用',
  `data_scope` tinyint NOT NULL DEFAULT 0 COMMENT '数据范围：0-本人可见，1-本部门及以下数据，2-本部门数据，3-自定义数据，4-所有数据',
  `sort` int NOT NULL DEFAULT 0 COMMENT '角色排序',
  `description` varchar(500) DEFAULT NULL COMMENT '角色描述',
  `is_system` tinyint NOT NULL DEFAULT 0 COMMENT '是否系统角色：0-否，1-是（系统角色不可删除）',
  `parent_id` bigint DEFAULT 0 COMMENT '父角色ID，用于角色层级和权限继承',
  `level` int NOT NULL DEFAULT 1 COMMENT '角色层级',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id` bigint DEFAULT NULL COMMENT '创建者ID',
  `creator_name` varchar(100) DEFAULT NULL COMMENT '创建者名称',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id` bigint DEFAULT NULL COMMENT '更新者ID',
  `updater_name` varchar(100) DEFAULT NULL COMMENT '更新者名称',
  `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '删除标志：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_code` (`role_code`),
  KEY `idx_parent_id` (`parent_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色表';

-- ========================================================================
-- 菜单表 (t_menu)
-- ========================================================================
DROP TABLE IF EXISTS `t_menu`;
CREATE TABLE `t_menu` (
  `id` bigint NOT NULL COMMENT '菜单ID',
  `menu_name` varchar(100) NOT NULL COMMENT '菜单名称',
  `parent_id` bigint NOT NULL DEFAULT 0 COMMENT '父级菜单ID（一级菜单的ID为0）',
  `parent_name` varchar(100) DEFAULT NULL COMMENT '父级菜单名称',
  `sort` int NOT NULL DEFAULT 0 COMMENT '菜单排序',
  `url` varchar(500) DEFAULT NULL COMMENT '菜单路径（前端路由路径）',
  `route_name` varchar(100) DEFAULT NULL COMMENT '菜单路由名称',
  `component` varchar(500) DEFAULT NULL COMMENT '组件路径',
  `perms` varchar(500) DEFAULT NULL COMMENT '授权标识（多个使用英文逗号分隔，如：user:add,user:update）',
  `type` tinyint NOT NULL COMMENT '菜单类型：0-目录，1-菜单，2-按钮',
  `icon` varchar(100) DEFAULT NULL COMMENT '菜单图标',
  `visible` tinyint NOT NULL DEFAULT 1 COMMENT '是否可见：0-隐藏，1-显示',
  `is_cache` tinyint NOT NULL DEFAULT 0 COMMENT '是否缓存：0-不缓存，1-缓存',
  `is_frame` tinyint NOT NULL DEFAULT 0 COMMENT '是否外链：0-否，1-是',
  `link` varchar(500) DEFAULT NULL COMMENT '外链地址',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '菜单状态：0-停用，1-正常',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id` bigint DEFAULT NULL COMMENT '创建者ID',
  `creator_name` varchar(100) DEFAULT NULL COMMENT '创建者名称',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id` bigint DEFAULT NULL COMMENT '更新者ID',
  `updater_name` varchar(100) DEFAULT NULL COMMENT '更新者名称',
  `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '删除标志：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_parent_id` (`parent_id`),
  KEY `idx_type` (`type`),
  KEY `idx_status` (`status`),
  KEY `idx_visible` (`visible`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜单表';

-- ========================================================================
-- 权限表 (t_permission)
-- ========================================================================
DROP TABLE IF EXISTS `t_permission`;
CREATE TABLE `t_permission` (
  `id` bigint NOT NULL COMMENT '权限ID',
  `permission_code` varchar(100) NOT NULL COMMENT '权限编码，如：user:add, user:delete',
  `permission_name` varchar(100) NOT NULL COMMENT '权限名称',
  `permission_type` tinyint NOT NULL COMMENT '权限类型：0-接口权限，1-菜单权限，2-按钮权限，3-数据权限，4-字段权限',
  `description` varchar(500) DEFAULT NULL COMMENT '权限描述',
  `module` varchar(50) DEFAULT NULL COMMENT '所属模块',
  `resource_path` varchar(500) DEFAULT NULL COMMENT '资源路径，如：/api/v1/users/**',
  `http_method` varchar(100) DEFAULT NULL COMMENT 'HTTP方法，如：GET, POST, PUT, DELETE，多个用逗号分隔',
  `menu_id` bigint DEFAULT NULL COMMENT '菜单ID，如果是菜单或按钮权限',
  `sort` int NOT NULL DEFAULT 0 COMMENT '排序',
  `is_system` tinyint NOT NULL DEFAULT 0 COMMENT '是否系统权限（系统权限不可删除）',
  `parent_id` bigint DEFAULT 0 COMMENT '父级权限ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id` bigint DEFAULT NULL COMMENT '创建者ID',
  `creator_name` varchar(100) DEFAULT NULL COMMENT '创建者名称',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id` bigint DEFAULT NULL COMMENT '更新者ID',
  `updater_name` varchar(100) DEFAULT NULL COMMENT '更新者名称',
  `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '删除标志：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_permission_code` (`permission_code`),
  KEY `idx_permission_type` (`permission_type`),
  KEY `idx_menu_id` (`menu_id`),
  KEY `idx_resource_path` (`resource_path`),
  KEY `idx_parent_id` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='权限表';

-- ========================================================================
-- 用户角色关联表 (t_user_role)
-- ========================================================================
DROP TABLE IF EXISTS `t_user_role`;
CREATE TABLE `t_user_role` (
  `id` bigint NOT NULL COMMENT '关联ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id` bigint DEFAULT NULL COMMENT '创建者ID',
  `creator_name` varchar(100) DEFAULT NULL COMMENT '创建者名称',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id` bigint DEFAULT NULL COMMENT '更新者ID',
  `updater_name` varchar(100) DEFAULT NULL COMMENT '更新者名称',
  `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '删除标志：0-未删除，1-已删除',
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
  `id` bigint NOT NULL COMMENT '关联ID' COMMENT '角色ID',
  `menu_id` bigint NOT NULL COMMENT '菜单ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id` bigint DEFAULT NULL COMMENT '创建者ID',
  `creator_name` varchar(100) DEFAULT NULL COMMENT '创建者名称',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id` bigint DEFAULT NULL COMMENT '更新者ID',
  `updater_name` varchar(100) DEFAULT NULL COMMENT '更新者名称',
  `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '删除标志：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_menu` (`role_id`, `menu_id`),
  KEY `idx_role_id` (`role_id`),
  KEY `idx_menu_id` (`menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色菜单关联表';

-- ========================================================================
-- 角色权限关联表 (t_role_permission)
-- ========================================================================
DROP TABLE IF EXISTS `t_role_permission`;
CREATE TABLE `t_role_permission` (
  `id` bigint NOT NULL COMMENT '关联ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `permission_id` bigint NOT NULL COMMENT '权限ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id` bigint DEFAULT NULL COMMENT '创建者ID',
  `creator_name` varchar(100) DEFAULT NULL COMMENT '创建者名称',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id` bigint DEFAULT NULL COMMENT '更新者ID',
  `updater_name` varchar(100) DEFAULT NULL COMMENT '更新者名称',
  `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '删除标志：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_permission` (`role_id`, `permission_id`),
  KEY `idx_role_id` (`role_id`),
  KEY `idx_permission_id` (`permission_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色权限关联表';

-- ========================================================================
-- 用户部门关联表 (t_user_dept)
-- ========================================================================
DROP TABLE IF EXISTS `t_user_dept`;
CREATE TABLE `t_user_dept` (
  `id` bigint NOT NULL COMMENT '关联ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `dept_id` bigint NOT NULL COMMENT '部门ID',
  `is_primary` tinyint NOT NULL DEFAULT 1 COMMENT '是否主部门：0-否，1-是',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id` bigint DEFAULT NULL COMMENT '创建者ID',
  `creator_name` varchar(100) DEFAULT NULL COMMENT '创建者名称',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id` bigint DEFAULT NULL COMMENT '更新者ID',
  `updater_name` varchar(100) DEFAULT NULL COMMENT '更新者名称',
  `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '删除标志：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_dept` (`user_id`, `dept_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_dept_id` (`dept_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户部门关联表';

-- ========================================================================
-- 角色部门关联表 (t_role_dept)
-- ========================================================================
DROP TABLE IF EXISTS `t_role_dept`;
CREATE TABLE `t_role_dept` (
  `id` bigint NOT NULL COMMENT '关联ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `dept_id` bigint NOT NULL COMMENT '部门ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id` bigint DEFAULT NULL COMMENT '创建者ID',
  `creator_name` varchar(100) DEFAULT NULL COMMENT '创建者名称',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id` bigint DEFAULT NULL COMMENT '更新者ID',
  `updater_name` varchar(100) DEFAULT NULL COMMENT '更新者名称',
  `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '删除标志：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_dept` (`role_id`, `dept_id`),
  KEY `idx_role_id` (`role_id`),
  KEY `idx_dept_id` (`dept_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色部门关联表（用于自定义数据权限）';
