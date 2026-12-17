-- ===================== 缓存治理（P3 审批） =====================
-- 命名空间审批表：审批粒度=group+name（非具体 key）
CREATE TABLE IF NOT EXISTS `t_cache_namespace` (
  `id`           BIGINT       NOT NULL              COMMENT '记录ID',
  `app_name`     VARCHAR(64)  NOT NULL              COMMENT '应用名',
  `group_name`   VARCHAR(64)  NOT NULL              COMMENT '缓存组',
  `cache_name`   VARCHAR(128) NOT NULL              COMMENT '缓存名称',
  `status`       TINYINT      NOT NULL DEFAULT 0    COMMENT '审批状态：0待审批 1已批准 2已拒绝 3已禁用',
  `apply_reason` VARCHAR(500) DEFAULT NULL          COMMENT '申请理由',
  `applicant_id` BIGINT       DEFAULT NULL          COMMENT '申请人ID',
  `approver_id`  BIGINT       DEFAULT NULL          COMMENT '审批人ID',
  `approve_time` DATETIME     DEFAULT NULL          COMMENT '审批时间',
  `remark`       VARCHAR(500) DEFAULT NULL          COMMENT '备注/拒绝理由',
  `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id`   BIGINT       DEFAULT NULL          COMMENT '创建者',
  `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id`   BIGINT       DEFAULT NULL          COMMENT '更新者',
  `del_flag`     TINYINT      NOT NULL DEFAULT 0    COMMENT '删除标志：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cache_namespace` (`app_name`, `group_name`, `cache_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='缓存命名空间审批表';

-- 应用级治理模式：OBSERVE-观察（未审批只告警） / ENFORCE-强制（未审批绕过缓存）
CREATE TABLE IF NOT EXISTS `t_cache_governance_mode` (
  `id`          BIGINT      NOT NULL              COMMENT '记录ID',
  `app_name`    VARCHAR(64) NOT NULL              COMMENT '应用名',
  `mode`        VARCHAR(16) NOT NULL DEFAULT 'OBSERVE' COMMENT '治理模式：OBSERVE/ENFORCE',
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id`  BIGINT      DEFAULT NULL          COMMENT '创建者',
  `update_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id`  BIGINT      DEFAULT NULL          COMMENT '更新者',
  `del_flag`    TINYINT     NOT NULL DEFAULT 0    COMMENT '删除标志：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_governance_mode_app` (`app_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='缓存治理模式表';

-- ===================== 权限按钮 =====================
INSERT IGNORE INTO `t_menu`
  (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`)
VALUES
  (124, '缓存审批', 'system::cache:approve', 2, 2, 17, '', '', NULL, NULL, 1, 1, 0, 0);

-- 仅授予超级管理员（角色1）
INSERT IGNORE INTO `t_role_menu` (`id`, `role_id`, `menu_id`, `tenant_id`)
VALUES (1124, 1, 124, 0);
