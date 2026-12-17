-- ========================================================================
-- RBAC 初始化数据（与 infinite-admin-web/mock/index.ts 的静态演示数据对齐）
-- 表结构与 infinite-system 实体 (@Table) 严格对齐。
-- 演示账号统一使用 admin123；数据库中只保存 BCrypt 哈希。
-- ========================================================================

USE infinite;

-- ===================== 部门 =====================
INSERT IGNORE INTO `t_dept`
  (`id`, `name`, `parent_id`, `sort`, `leader_user_id`, `phone`, `email`, `status`, `tenant_id`)
VALUES
  (1, 'Infinite 总部', 0, 1, 1, '13800000001', 'hq@infinite.island', 1, 0),
  (2, '岛屿开发部', 1, 1, 2, '13800000002', 'dev@infinite.island', 1, 0),
  (3, '岛屿运营部', 1, 2, 3, '13800000003', 'ops@infinite.island', 1, 0),
  (4, '狸端机商店', 3, 1, NULL, '13800000004', NULL, 1, 0),
  (5, '博物馆', 3, 2, NULL, '13800000005', NULL, 0, 0);

-- ===================== 岗位 =====================
INSERT IGNORE INTO `t_post`
  (`id`, `code`, `name`, `sort`, `status`, `remark`, `tenant_id`)
VALUES
  (1, 'ceo', '岛主', 1, 1, '小岛最高负责人', 0),
  (2, 'island_dev', '岛屿开发工程师', 2, 1, '负责小岛设施建造', 0),
  (3, 'island_ops', '岛屿运营专员', 3, 1, '负责小岛运营', 0),
  (4, 'designer', '岛屿设计师', 4, 1, '负责服装与家装设计', 0),
  (5, 'fisherman', '资深钓鱼人', 5, 0, '已停招', 0);

-- ===================== 角色 =====================
-- data_scope: 0-本人，1-本部门及以下，2-本部门，3-自定义，4-全部
INSERT IGNORE INTO `t_role`
  (`id`, `name`, `code`, `sort`, `data_scope`, `data_scope_dept_ids`, `status`, `type`, `remark`, `tenant_id`)
VALUES
  (1, '超级管理员', 'SUPER_ADMIN', 1, 4, '[]', 1, 1, '拥有一切权限', 0),
  (2, '岛屿管理员', 'island_admin', 2, 1, '[]', 1, 2, '管理小岛日常事务', 0),
  (3, '岛屿运营', 'island_ops', 3, 2, '[]', 1, 2, NULL, 0),
  (4, '访客', 'guest', 4, 0, '[]', 0, 2, '只能参观不能操作', 0);

-- ===================== 菜单 =====================
-- type: 0-目录 1-菜单 2-按钮；菜单查询权限与后端 QueryController 对齐
INSERT IGNORE INTO `t_menu`
  (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`)
VALUES
  (1, '工作台', '', 1, 0, 0, '/', 'icon-map', 'dashboard/index', 'Dashboard', 1, 1, 1, 0),
  (10, '系统管理', '', 0, 1, 0, '/system', 'icon-design', NULL, NULL, 1, 1, 0, 1),
  (11, '用户管理', 'system::user:query', 1, 1, 10, '/system/user', 'icon-chat', 'system/user/index', 'UserManagement', 1, 1, 0, 0),
  (12, '角色管理', 'system::role:query', 1, 2, 10, '/system/role', 'icon-variant', 'system/role/index', 'RoleManagement', 1, 1, 0, 0),
  (13, '菜单管理', 'system::menu:query', 1, 3, 10, '/system/menu', 'icon-design', 'system/menu/index', 'MenuManagement', 1, 1, 0, 0),
  (14, '部门管理', 'system::dept:query', 1, 4, 10, '/system/dept', 'icon-helicopter', 'system/dept/index', 'DeptManagement', 1, 1, 0, 0),
  (15, '岗位管理', 'system::post:query', 1, 5, 10, '/system/post', 'icon-diy', 'system/post/index', 'PostManagement', 1, 1, 0, 0),
  (20, '个人中心', '', 1, 9, 0, '/profile', 'icon-camera', 'profile/index', 'Profile', 1, 1, 0, 0),
  (110, '用户新增', 'system::user:create', 2, 1, 11, '', '', NULL, NULL, 1, 1, 0, 0),
  (111, '用户更新', 'system::user:update', 2, 2, 11, '', '', NULL, NULL, 1, 1, 0, 0),
  (112, '用户删除', 'system::user:delete', 2, 3, 11, '', '', NULL, NULL, 1, 1, 0, 0),
  (113, '重置密码', 'system::user:update-pwd', 2, 4, 11, '', '', NULL, NULL, 1, 1, 0, 0),
  -- 租户管理与套餐管理：仅系统租户使用，不包含在租户套餐内
  (16, '租户管理', 'system::tenant:query', 1, 6, 10, '/system/tenant', 'icon-helicopter', 'system/tenant/index', 'TenantManagement', 1, 1, 0, 0),
  (17, '缓存监控', 'system::cache:query', 1, 7, 10, '/system/cache', 'icon-diy', 'system/cache/index', 'CacheMonitor', 1, 1, 0, 0),
  (114, '租户查询', 'system::tenant:query', 2, 1, 16, '', '', NULL, NULL, 1, 1, 0, 0),
  (115, '租户创建', 'system::tenant:create', 2, 2, 16, '', '', NULL, NULL, 1, 1, 0, 0),
  (116, '租户更新', 'system::tenant:update', 2, 3, 16, '', '', NULL, NULL, 1, 1, 0, 0),
  (117, '租户删除', 'system::tenant:delete', 2, 4, 16, '', '', NULL, NULL, 1, 1, 0, 0),
  (118, '套餐查询', 'system::package:query', 2, 5, 16, '', '', NULL, NULL, 1, 1, 0, 0),
  (119, '套餐创建', 'system::package:create', 2, 6, 16, '', '', NULL, NULL, 1, 1, 0, 0),
  (120, '套餐更新', 'system::package:update', 2, 7, 16, '', '', NULL, NULL, 1, 1, 0, 0),
  (121, '套餐删除', 'system::package:delete', 2, 8, 16, '', '', NULL, NULL, 1, 1, 0, 0),
  (122, '踢下线', 'system::user:kick', 2, 5, 11, '', '', NULL, NULL, 1, 1, 0, 0),
  (123, '缓存参数设置', 'system::cache:update', 2, 1, 17, '', '', NULL, NULL, 1, 1, 0, 0),
  (124, '缓存审批', 'system::cache:approve', 2, 2, 17, '', '', NULL, NULL, 1, 1, 0, 0);

-- ===================== 用户 =====================
-- 下列演示账号共用 admin123；BCrypt 哈希沿用后端已验证的管理员种子哈希。
INSERT IGNORE INTO `t_sys_user`
  (`id`, `username`, `password`, `nickname`, `remark`, `dept_id`, `post_ids`, `email`, `mobile`, `sex`, `avatar`, `status`, `login_ip`, `login_date`, `tenant_id`)
VALUES
  (1, 'admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '西施惠', '系统管理员', 1, '[1]', 'admin@infinite.island', '13800138000', 1, '', 1, '127.0.0.1', '2025-08-30 08:30:00', 0),
  (2, 'tanuki', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '狸克', '岛屿开发负责人', 2, '[2]', 'tanuki@infinite.island', '13800138001', 0, '', 1, NULL, NULL, 0),
  (3, 'mabelle', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '麻儿', NULL, 3, '[3]', 'mabelle@infinite.island', '13800138002', 1, '', 1, NULL, NULL, 0),
  (4, 'flick', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '阿岚', '昆虫爱好者', 2, '[2,4]', 'flick@infinite.island', '13800138003', 0, '', 1, NULL, NULL, 0),
  (5, 'cj', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '俞司廷', NULL, 4, '[3]', NULL, '13800138004', 0, '', 1, NULL, NULL, 0),
  (6, 'sable', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '刺猬婆婆', NULL, 4, '[4]', 'sable@infinite.island', NULL, 1, '', 1, NULL, NULL, 0),
  (7, 'kk', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'K.K.', '周末来岛上开演唱会', 5, '[4]', NULL, '13800138006', 0, '', 1, NULL, NULL, 0),
  (8, 'tom', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '汤姆', NULL, 2, '[2]', NULL, NULL, 0, '', 0, NULL, NULL, 0),
  (9, 'ankha', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '艳后', NULL, 3, '[3]', 'ankha@infinite.island', NULL, 1, '', 1, NULL, NULL, 0),
  (10, 'raymond', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '杰克', '高冷学霸猫', 2, '[2,4]', 'raymond@infinite.island', NULL, 0, '', 1, NULL, NULL, 0),
  (11, 'marshal', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '润润', NULL, 3, '[3]', NULL, '13800138011', 0, '', 1, NULL, NULL, 0),
  (12, 'zucker', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '章立安', '多次登录失败被锁定', 5, '[3]', NULL, NULL, 0, '', 2, NULL, NULL, 0),
  (13, 'dom', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '小唐', NULL, 2, '[2]', 'dom@infinite.island', NULL, 0, '', 1, NULL, NULL, 0);

-- ===================== 用户-角色关联 =====================
INSERT IGNORE INTO `t_user_role` (`id`, `user_id`, `role_id`, `tenant_id`) VALUES
  (1, 1, 1, 0),
  (2, 2, 2, 0),
  (3, 3, 3, 0),
  (4, 4, 2, 0),
  (5, 5, 3, 0),
  (6, 6, 3, 0),
  (7, 7, 2, 0),
  (8, 8, 4, 0),
  (9, 9, 2, 0),
  (10, 10, 2, 0),
  (11, 11, 3, 0),
  (12, 12, 4, 0),
  (13, 13, 2, 0);

-- ===================== 角色-菜单关联 =====================
-- 关联主键按 role_id * 1000 + menu_id 生成，确保跨角色不冲突。
INSERT IGNORE INTO `t_role_menu` (`id`, `role_id`, `menu_id`, `tenant_id`)
SELECT 1000 + `id`, 1, `id`, 0 FROM `t_menu`;

INSERT IGNORE INTO `t_role_menu` (`id`, `role_id`, `menu_id`, `tenant_id`)
SELECT 2000 + `id`, 2, `id`, 0 FROM `t_menu`
WHERE `id` IN (1, 10, 11, 12, 14, 15, 20, 110, 111);

INSERT IGNORE INTO `t_role_menu` (`id`, `role_id`, `menu_id`, `tenant_id`)
SELECT 3000 + `id`, 3, `id`, 0 FROM `t_menu`
WHERE `id` IN (1, 10, 11, 14, 15, 20);

INSERT IGNORE INTO `t_role_menu` (`id`, `role_id`, `menu_id`, `tenant_id`)
SELECT 4000 + `id`, 4, `id`, 0 FROM `t_menu`
WHERE `id` IN (1, 20);
