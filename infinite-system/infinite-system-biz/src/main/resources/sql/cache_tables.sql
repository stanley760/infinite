-- ===================== 缓存监控（只读可视化） =====================
-- 实例注册表：业务应用启动注册 + 心跳 upsert
CREATE TABLE IF NOT EXISTS `t_cache_instance` (
  `id`             BIGINT       NOT NULL              COMMENT '记录ID',
  `app_name`       VARCHAR(64)  NOT NULL              COMMENT '应用名',
  `instance_id`    VARCHAR(64)  NOT NULL              COMMENT '实例标识 ip:port',
  `tenant_id`      BIGINT       DEFAULT NULL          COMMENT '租户编号（信息展示，不做隔离）',
  `group_name`     VARCHAR(64)  NOT NULL              COMMENT '缓存组',
  `cache_name`     VARCHAR(128) NOT NULL              COMMENT '缓存名称',
  `cache_type`     VARCHAR(16)  NOT NULL              COMMENT '缓存类型：LOCAL/REMOTE/MIXED',
  `client_type`    VARCHAR(32)  DEFAULT NULL          COMMENT '客户端类型',
  `key_prefix`     VARCHAR(128) DEFAULT NULL          COMMENT 'key 前缀',
  `expire_ms`      BIGINT       DEFAULT NULL          COMMENT '写入后过期时间(ms)',
  `status`         TINYINT      NOT NULL DEFAULT 1    COMMENT '状态：1在线 0离线',
  `last_heartbeat` DATETIME     DEFAULT NULL          COMMENT '最近心跳时间',
  `create_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id`     BIGINT       DEFAULT NULL          COMMENT '创建者',
  `update_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id`     BIGINT       DEFAULT NULL          COMMENT '更新者',
  `del_flag`       TINYINT      NOT NULL DEFAULT 0    COMMENT '删除标志：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cache_instance` (`app_name`, `instance_id`, `group_name`, `cache_name`),
  KEY `idx_heartbeat` (`status`, `last_heartbeat`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='缓存实例注册表';

-- 统计快照表：时序数据，保留 7 天（CacheStatCleanupTask 定时清理）
CREATE TABLE IF NOT EXISTS `t_cache_stat` (
  `id`             BIGINT       NOT NULL              COMMENT '记录ID',
  `app_name`       VARCHAR(64)  NOT NULL              COMMENT '应用名',
  `instance_id`    VARCHAR(64)  NOT NULL              COMMENT '实例标识 ip:port',
  `tenant_id`      BIGINT       DEFAULT NULL          COMMENT '租户编号',
  `group_name`     VARCHAR(64)  DEFAULT NULL          COMMENT '缓存组',
  `cache_name`     VARCHAR(128) NOT NULL              COMMENT '缓存名称（多级缓存带 _local/_remote 后缀）',
  `stat_start`     DATETIME     DEFAULT NULL          COMMENT '统计窗口开始',
  `stat_end`       DATETIME     DEFAULT NULL          COMMENT '统计窗口结束',
  `get_hit`        BIGINT       DEFAULT 0             COMMENT '命中次数',
  `get_miss`       BIGINT       DEFAULT 0             COMMENT '未命中次数',
  `get_expire`     BIGINT       DEFAULT 0             COMMENT '过期次数',
  `get_fail`       BIGINT       DEFAULT 0             COMMENT 'Get 失败次数',
  `put_success`    BIGINT       DEFAULT 0             COMMENT 'Put 成功次数',
  `put_fail`       BIGINT       DEFAULT 0             COMMENT 'Put 失败次数',
  `remove_success` BIGINT       DEFAULT 0             COMMENT 'Remove 成功次数',
  `remove_fail`    BIGINT       DEFAULT 0             COMMENT 'Remove 失败次数',
  `load_success`   BIGINT       DEFAULT 0             COMMENT 'Load 成功次数',
  `load_fail`      BIGINT       DEFAULT 0             COMMENT 'Load 失败次数',
  `avg_get_time`   DOUBLE       DEFAULT NULL          COMMENT '平均 Get 耗时(ms)',
  `avg_put_time`   DOUBLE       DEFAULT NULL          COMMENT '平均 Put 耗时(ms)',
  `hit_rate`       DOUBLE       DEFAULT NULL          COMMENT '命中率 0~1',
  `qps`            DOUBLE       DEFAULT NULL          COMMENT 'Get QPS',
  `put_tps`        DOUBLE       DEFAULT NULL          COMMENT 'Put TPS',
  `create_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id`     BIGINT       DEFAULT NULL          COMMENT '创建者',
  `update_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id`     BIGINT       DEFAULT NULL          COMMENT '更新者',
  `del_flag`       TINYINT      NOT NULL DEFAULT 0    COMMENT '删除标志：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_stat_query` (`app_name`, `cache_name`, `stat_end`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='缓存统计快照表';

-- ===================== 菜单与权限 =====================
-- 缓存监控菜单：权限标识 system::cache:query，与后端 @PreAuthorize、前端 nav/路由守卫一致
INSERT IGNORE INTO `t_menu`
  (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`)
VALUES
  (17, '缓存监控', 'system::cache:query', 1, 7, 10, '/system/cache', 'icon-diy', 'system/cache/index', 'CacheMonitor', 1, 1, 0, 0);

-- 仅授予超级管理员（角色1）；其他角色需管理员在角色管理界面显式授权
INSERT IGNORE INTO `t_role_menu` (`id`, `role_id`, `menu_id`, `tenant_id`)
VALUES (1017, 1, 17, 0);


-- ===================== 缓存参数覆盖 =====================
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


-- ===================== 缓存治理 =====================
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