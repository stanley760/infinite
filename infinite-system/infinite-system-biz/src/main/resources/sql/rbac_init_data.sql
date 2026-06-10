-- ========================================================================
-- RBAC 初始化数据脚本
-- ========================================================================

USE infinite;

-- 插入管理员用户
-- 密码: admin123 (BCrypt 加密)
INSERT IGNORE INTO `t_user` (`id`,`user_no`,`user_name`,`nick_name`,`password`,`gender`,`email`,`telPhone`,`status`,`create_time`,`creator_name`) VALUES
(1,'U000001','admin','系统管理员', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi',0,'admin@infinite.io','13800138000',1,NOW(),'system');
-- ========================================================================
-- 插入系统角色
-- ========================================================================
INSERT INTO `t_role` (`id`, `role_code`, `role_name`, `status`, `data_scope`, `sort`, `description`, `is_system`, `parent_id`, `level`, `create_time`, `creator_id`, `creator_name`, `update_time`, `updater_id`, `updater_name`, `del_flag`) VALUES
(1, 'SUPER_ADMIN', '超级管理员', 1, 4, 1, '系统超级管理员，拥有所有权限', 1, 0, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(2, 'ADMIN', '管理员', 1, 3, 2, '系统管理员', 1, 0, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(3, 'USER', '普通用户', 1, 0, 3, '系统普通用户', 1, 0, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0);

-- ========================================================================
-- 插入系统菜单
-- ========================================================================
INSERT INTO `t_menu` (`id`, `menu_name`, `parent_id`, `parent_name`, `sort`, `url`, `route_name`, `component`, `perms`, `type`, `icon`, `visible`, `is_cache`, `is_frame`, `link`, `status`, `create_time`, `creator_id`, `creator_name`, `update_time`, `updater_id`, `updater_name`, `del_flag`) VALUES
-- 系统管理
(1, '系统管理', 0, NULL, 1, '/system', 'System', NULL, NULL, 0, 'setting', 1, 0, 0, NULL, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0),
-- 用户管理
(2, '用户管理', 1, '系统管理', 1, '/system/user', 'User', 'system/user/index', 'system:user:list', 1, 'user', 1, 0, 0, NULL, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0),
-- 角色管理
(3, '角色管理', 1, '系统管理', 2, '/system/role', 'Role', 'system/role/index', 'system:role:list', 1, 'team', 1, 0, 0, NULL, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0),
-- 菜单管理
(4, '菜单管理', 1, '系统管理', 3, '/system/menu', 'Menu', 'system/menu/index', 'system:menu:list', 1, 'menu', 1, 0, 0, NULL, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0),
-- 权限管理
(5, '权限管理', 1, '系统管理', 4, '/system/permission', 'Permission', 'system/permission/index', 'system:permission:list', 1, 'lock', 1, 0, 0, NULL, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0),
-- 部门管理
(6, '部门管理', 1, '系统管理', 5, '/system/dept', 'Dept', 'system/dept/index', 'system:dept:list', 1, 'tree', 1, 0, 0, NULL, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0);

-- ========================================================================
-- 插入按钮菜单（用于细粒度权限控制）
-- ========================================================================
INSERT INTO `t_menu` (`id`, `menu_name`, `parent_id`, `parent_name`, `sort`, `url`, `route_name`, `component`, `perms`, `type`, `icon`, `visible`, `is_cache`, `is_frame`, `link`, `status`, `create_time`, `creator_id`, `creator_name`, `update_time`, `updater_id`, `updater_name`, `del_flag`) VALUES
-- 用户管理按钮
(101, '新增用户', 2, '用户管理', 1, NULL, NULL, NULL, 'system:user:add', 2, NULL, 1, 0, 0, NULL, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(102, '修改用户', 2, '用户管理', 2, NULL, NULL, NULL, 'system:user:update', 2, NULL, 1, 0, 0, NULL, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(103, '删除用户', 2, '用户管理', 3, NULL, NULL, NULL, 'system:user:delete', 2, NULL, 1, 0, 0, NULL, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(104, '导出用户', 2, '用户管理', 4, NULL, NULL, NULL, 'system:user:export', 2, NULL, 1, 0, 0, NULL, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(105, '重置密码', 2, '用户管理', 5, NULL, NULL, NULL, 'system:user:resetPassword', 2, NULL, 1, 0, 0, NULL, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0),
-- 角色管理按钮
(201, '新增角色', 3, '角色管理', 1, NULL, NULL, NULL, 'system:role:add', 2, NULL, 1, 0, 0, NULL, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(202, '修改角色', 3, '角色管理', 2, NULL, NULL, NULL, 'system:role:update', 2, NULL, 1, 0, 0, NULL, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(203, '删除角色', 3, '角色管理', 3, NULL, NULL, NULL, 'system:role:delete', 2, NULL, 1, 0, 0, NULL, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0),
-- 菜单管理按钮
(301, '新增菜单', 4, '菜单管理', 1, NULL, NULL, NULL, 'system:menu:add', 2, NULL, 1, 0, 0, NULL, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(302, '修改菜单', 4, '菜单管理', 2, NULL, NULL, NULL, 'system:menu:update', 2, NULL, 1, 0, 0, NULL, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(303, '删除菜单', 4, '菜单管理', 3, NULL, NULL, NULL, 'system:menu:delete', 2, NULL, 1, 0, 0, NULL, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0),
-- 权限管理按钮
(401, '新增权限', 5, '权限管理', 1, NULL, NULL, NULL, 'system:permission:add', 2, NULL, 1, 0, 0, NULL, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(402, '修改权限', 5, '权限管理', 2, NULL, NULL, NULL, 'system:permission:update', 2, NULL, 1, 0, 0, NULL, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(403, '删除权限', 5, '权限管理', 3, NULL, NULL, NULL, 'system:permission:delete', 2, NULL, 1, 0, 0, NULL, 1, NOW(), 1, 'system', NOW(), 1, 'system', 0);

-- ========================================================================
-- 插入系统权限
-- ========================================================================
INSERT INTO `t_permission` (`id`, `permission_code`, `permission_name`, `permission_type`, `description`, `module`, `resource_path`, `http_method`, `menu_id`, `sort`, `is_system`, `parent_id`, `create_time`, `creator_id`, `creator_name`, `update_time`, `updater_id`, `updater_name`, `del_flag`) VALUES
-- 接口权限
(1001, 'api:system:user:list', '查询用户列表', 0, '查询用户列表接口权限', 'system', '/api/v1/system/users/**', 'GET', 2, 1, 1, 0, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(1002, 'api:system:user:add', '新增用户', 0, '新增用户接口权限', 'system', '/api/v1/system/users', 'POST', 101, 2, 1, 0, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(1003, 'api:system:user:update', '修改用户', 0, '修改用户接口权限', 'system', '/api/v1/system/users/**', 'PUT', 102, 3, 1, 0, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(1004, 'api:system:user:delete', '删除用户', 0, '删除用户接口权限', 'system', '/api/v1/system/users/**', 'DELETE', 103, 4, 1, 0, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(1005, 'api:system:role:list', '查询角色列表', 0, '查询角色列表接口权限', 'system', '/api/v1/system/roles/**', 'GET', 3, 5, 1, 0, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(1006, 'api:system:role:add', '新增角色', 0, '新增角色接口权限', 'system', '/api/v1/system/roles', 'POST', 201, 6, 1, 0, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(1007, 'api:system:role:update', '修改角色', 0, '修改角色接口权限', 'system', '/api/v1/system/roles/**', 'PUT', 202, 7, 1, 0, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(1008, 'api:system:role:delete', '删除角色', 0, '删除角色接口权限', 'system', '/api/v1/system/roles/**', 'DELETE', 203, 8, 1, 0, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(1009, 'api:system:menu:list', '查询菜单列表', 0, '查询菜单列表接口权限', 'system', '/api/v1/system/menus/**', 'GET', 4, 9, 1, 0, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(1010, 'api:system:menu:add', '新增菜单', 0, '新增菜单接口权限', 'system', '/api/v1/system/menus', 'POST', 301, 10, 1, 0, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(1011, 'api:system:menu:update', '修改菜单', 0, '修改菜单接口权限', 'system', '/api/v1/system/menus/**', 'PUT', 302, 11, 1, 0, NOW(), 1, 'system', NOW(), 1, 'system', 0),
(1012, 'api:system:menu:delete', '删除菜单', 0, '删除菜单接口权限', 'system', '/api/v1/system/menus/**', 'DELETE', 303, 12, 1, 0, NOW(), 1, 'system', NOW(), 1, 'system', 0);

-- ========================================================================
-- 为超级管理员分配所有权限
-- ========================================================================
-- 为超级管理员分配所有菜单
INSERT INTO `t_role_menu` (`id`, `role_id`, `menu_id`, `create_time`, `creator_id`, `creator_name`, `update_time`, `updater_id`, `updater_name`, `del_flag`)
SELECT @row_number := @row_number + 1 AS id, 1 AS role_id, `id` AS menu_id, NOW() AS create_time, 1 AS creator_id, 'system' AS creator_name, NOW() AS update_time, 1 AS updater_id, 'system' AS updater_name, 0 AS del_flag
FROM (SELECT @row_number := 0) r, `t_menu`;

-- 为超级管理员分配所有权限
INSERT INTO `t_role_permission` (`id`, `role_id`, `permission_id`, `create_time`, `creator_id`, `creator_name`, `update_time`, `updater_id`, `updater_name`, `del_flag`)
SELECT @row_number := @row_number + 1 AS id, 1 AS role_id, `id` AS permission_id, NOW() AS create_time, 1 AS creator_id, 'system' AS creator_name, NOW() AS update_time, 1 AS updater_id, 'system' AS updater_name, 0 AS del_flag
FROM (SELECT @row_number := 0) r, `t_permission`;
