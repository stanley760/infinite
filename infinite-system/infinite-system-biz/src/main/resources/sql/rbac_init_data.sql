-- ========================================================================
-- RBAC 初始化数据脚本
-- 表结构与 infinite-system 实体 (@Table) 严格对齐：
--   t_sys_user / t_role / t_menu / t_user_role / t_role_menu
-- 权限标识使用双冒号 system::xxx:yyy，与各 Controller 的 @PreAuthorize 表达式一致
-- ========================================================================

USE infinite;

-- ===================== 用户 =====================
-- 管理员账号: admin / admin123 （BCrypt 加密）
INSERT IGNORE INTO `t_sys_user`
  (`id`, `username`, `password`, `nickname`, `remark`, `dept_id`, `post_ids`, `email`, `mobile`, `sex`, `avatar`, `status`, `tenant_id`)
VALUES
  (1, 'admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '系统管理员', '超级管理员', NULL, '[]', 'admin@infinite.io', '13800138000', 0, '', 1, 0);

-- ===================== 角色 =====================
-- type: 1-系统内置 2-自定义；data_scope: 0-本人 1-本部门及以下 2-本部门 3-自定义 4-全部
INSERT IGNORE INTO `t_role`
  (`id`, `name`, `code`, `sort`, `data_scope`, `data_scope_dept_ids`, `status`, `type`, `remark`, `tenant_id`)
VALUES
  (1, '超级管理员', 'SUPER_ADMIN', 1, 4, '[]', 1, 1, '系统超级管理员，拥有所有权限', 0),
  (2, '管理员',     'ADMIN',       2, 2, '[]', 1, 1, '系统管理员',                   0),
  (3, '普通用户',   'USER',        3, 0, '[]', 1, 1, '系统普通用户',                 0);

-- ===================== 菜单 =====================
-- type: 0-目录 1-菜单 2-按钮
-- 目录
INSERT IGNORE INTO `t_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`) VALUES
  (1, '系统管理', '', 0, 1, 0, '/system', 'setting', NULL, NULL, 1, 1, 1, 1);

-- 菜单页（permission 与对应 *QueryController 的 @PreAuthorize 一致）
INSERT IGNORE INTO `t_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`) VALUES
  (2, '用户管理', 'system::user:query',       1, 1, 1, '/system/user',       'user',  'system/user/index',       'SystemUser',       1, 1, 1, 1),
  (3, '角色管理', 'system::role:query',       1, 2, 1, '/system/role',       'team',  'system/role/index',       'SystemRole',       1, 1, 1, 1),
  (4, '菜单管理', 'system::menu:query',       1, 3, 1, '/system/menu',       'menu',  'system/menu/index',       'SystemMenu',       1, 1, 1, 1),
  (5, '部门管理', 'system::dept:query',       1, 4, 1, '/system/dept',       'tree',  'system/dept/index',       'SystemDept',       1, 1, 1, 1),
  (6, '岗位管理', 'system::post:query',       1, 5, 1, '/system/post',       'post',  'system/post/index',       'SystemPost',       1, 1, 1, 1),
  (7, '权限管理', 'system::permission:assign-role-menu', 1, 6, 1, '/system/permission', 'lock', 'system/permission/index', 'SystemPermission', 1, 1, 1, 1);

-- 按钮（permission 与各 *Controller 写操作的 @PreAuthorize 一致）
INSERT IGNORE INTO `t_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`) VALUES
  -- 用户
  (101, '新增用户',   'system::user:create',     2, 1, 2, '', '', NULL, NULL, 1, 1, 1, 1),
  (102, '修改用户',   'system::user:update',     2, 2, 2, '', '', NULL, NULL, 1, 1, 1, 1),
  (103, '删除用户',   'system::user:delete',     2, 3, 2, '', '', NULL, NULL, 1, 1, 1, 1),
  (104, '重置密码',   'system::user:update-pwd', 2, 4, 2, '', '', NULL, NULL, 1, 1, 1, 1),
  -- 角色
  (201, '新增角色',   'system::role:create',     2, 1, 3, '', '', NULL, NULL, 1, 1, 1, 1),
  (202, '修改角色',   'system::role:update',     2, 2, 3, '', '', NULL, NULL, 1, 1, 1, 1),
  (203, '删除角色',   'system::role:delete',     2, 3, 3, '', '', NULL, NULL, 1, 1, 1, 1),
  -- 菜单
  (301, '新增菜单',   'system::menu:create',     2, 1, 4, '', '', NULL, NULL, 1, 1, 1, 1),
  (302, '修改菜单',   'system::menu:update',     2, 2, 4, '', '', NULL, NULL, 1, 1, 1, 1),
  (303, '删除菜单',   'system::menu:delete',     2, 3, 4, '', '', NULL, NULL, 1, 1, 1, 1),
  -- 部门
  (401, '新增部门',   'system::dept:create',     2, 1, 5, '', '', NULL, NULL, 1, 1, 1, 1),
  (402, '修改部门',   'system::dept:update',     2, 2, 5, '', '', NULL, NULL, 1, 1, 1, 1),
  (403, '删除部门',   'system::dept:delete',     2, 3, 5, '', '', NULL, NULL, 1, 1, 1, 1),
  -- 岗位
  (501, '新增岗位',   'system::post:create',     2, 1, 6, '', '', NULL, NULL, 1, 1, 1, 1),
  (502, '修改岗位',   'system::post:update',     2, 2, 6, '', '', NULL, NULL, 1, 1, 1, 1),
  (503, '删除岗位',   'system::post:delete',     2, 3, 6, '', '', NULL, NULL, 1, 1, 1, 1),
  -- 权限分配
  (601, '分配角色菜单',     'system::permission:assign-role-menu',       2, 1, 7, '', '', NULL, NULL, 1, 1, 1, 1),
  (602, '分配角色数据权限', 'system::permission:assign-role-data-scope', 2, 2, 7, '', '', NULL, NULL, 1, 1, 1, 1),
  (603, '分配用户角色',     'system::permission:assign-user-role',       2, 3, 7, '', '', NULL, NULL, 1, 1, 1, 1);

-- ===================== 用户-角色关联 =====================
-- admin 用户 ↔ 超级管理员角色
INSERT IGNORE INTO `t_user_role` (`id`, `user_id`, `role_id`, `tenant_id`) VALUES (1, 1, 1, 0);

-- ===================== 角色-菜单关联 =====================
-- 超级管理员(role_id=1) 拥有全部菜单
INSERT IGNORE INTO `t_role_menu` (`id`, `role_id`, `menu_id`, `tenant_id`)
SELECT m.id, 1, m.id, 0 FROM `t_menu` m WHERE NOT EXISTS (
  SELECT 1 FROM `t_role_menu` rm WHERE rm.role_id = 1 AND rm.menu_id = m.id
);

-- 管理员(role_id=2) 拥有除权限管理按钮外的菜单（排除 601-603）
INSERT IGNORE INTO `t_role_menu` (`id`, `role_id`, `menu_id`, `tenant_id`)
SELECT m.id, 2, m.id, 0 FROM `t_menu` m
WHERE m.id NOT IN (601, 602, 603)
  AND NOT EXISTS (SELECT 1 FROM `t_role_menu` rm WHERE rm.role_id = 2 AND rm.menu_id = m.id);
