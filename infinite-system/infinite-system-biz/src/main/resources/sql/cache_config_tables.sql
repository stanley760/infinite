-- ===================== 缓存参数覆盖（P2） =====================
CREATE TABLE IF NOT EXISTS `t_cache_config_override` (
  `id`                            BIGINT       NOT NULL              COMMENT '记录ID',
  `app_name`                      VARCHAR(64)  NOT NULL              COMMENT '应用名',
  `group_name`                    VARCHAR(64)  NOT NULL              COMMENT '缓存组',
  `cache_name`                    VARCHAR(128) NOT NULL              COMMENT '缓存名称',
  `expire_ms`                     BIGINT       DEFAULT NULL          COMMENT '写入后过期时间(ms)，NULL不覆盖',
  `cache_null_value`              TINYINT      DEFAULT NULL          COMMENT '是否缓存null，NULL不覆盖',
  `penetration_protect`           TINYINT      DEFAULT NULL          COMMENT '穿透保护，NULL不覆盖',
  `penetration_protect_timeout_ms` BIGINT      DEFAULT NULL          COMMENT '穿透保护超时(ms)，NULL不覆盖',
  `enabled`                       TINYINT      DEFAULT NULL          COMMENT '方法级启用开关，NULL不覆盖',
  `create_time`                   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id`                    BIGINT       DEFAULT NULL          COMMENT '创建者',
  `update_time`                   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id`                    BIGINT       DEFAULT NULL          COMMENT '更新者',
  `del_flag`                      TINYINT      NOT NULL DEFAULT 0    COMMENT '删除标志：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cache_override` (`app_name`, `group_name`, `cache_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='缓存参数覆盖表';

-- ===================== 权限按钮 =====================
-- 参数设置按钮：与后端 @PreAuthorize('system::cache:update')、前端按钮级守卫一致
INSERT IGNORE INTO `t_menu`
  (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`)
VALUES
  (123, '缓存参数设置', 'system::cache:update', 2, 1, 17, '', '', NULL, NULL, 1, 1, 0, 0);

-- 仅授予超级管理员（角色1）
INSERT IGNORE INTO `t_role_menu` (`id`, `role_id`, `menu_id`, `tenant_id`)
VALUES (1123, 1, 123, 0);
