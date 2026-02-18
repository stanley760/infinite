-- ============================================
-- 初始化管理员用户数据
-- 作者: sakura
-- 日期: 2024-03-25
-- 说明: 创建默认的系统管理员账号
-- ============================================

-- 插入管理员用户
-- 密码: admin123 (BCrypt 加密)
INSERT IGNORE INTO `t_user` (
    `id`,
    `user_no`,
    `user_name`,
    `nick_name`,
    `password`,
    `gender`,
    `email`,
    `telPhone`,
    `status`,
    `create_time`,
    `creator_name`
) VALUES (
    1,
    'U000001',
    'admin',
    '系统管理员',
    '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi',
    0,
    'admin@infinite.io',
    '13800138000',
    1,
    NOW(),
    'system'
);

-- 插入超级管理员角色
INSERT IGNORE INTO `t_role` (
    `id`,
    `role_name`,
    `role_code`,
    `description`,
    `status`,
    `create_time`,
    `creator_name`
) VALUES (
    1,
    '超级管理员',
    'SUPER_ADMIN',
    '拥有系统所有权限',
    1,
    NOW(),
    'system'
);

-- 关联用户和角色
INSERT IGNORE INTO `t_user_role` (
    `id`,
    `user_id`,
    `role_id`,
    `create_time`,
    `creator_name`
) VALUES (
    1,
    1,
    1,
    NOW(),
    'system'
);
