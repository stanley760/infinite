-- ========================================================================
-- OAuth2 数据库表结构设计
-- 参考 yudao-cloud OAuth2 实现，结合 infinite 项目 DDD 架构
-- 令牌为不透明 UUID 字符串，DB 为唯一存储源（可叠加 Redis 缓存）
-- ========================================================================

USE infinite;

-- ========================================================================
-- OAuth2 客户端表 (t_oauth2_client)
-- 全局表，不区分租户。管理后台登录固定使用 client_id = 'default'
-- ========================================================================
DROP TABLE IF EXISTS `t_oauth2_client`;
CREATE TABLE `t_oauth2_client` (
  `id`                                BIGINT       NOT NULL              COMMENT '客户端ID',
  `client_id`                         VARCHAR(64)  NOT NULL              COMMENT '客户端编号',
  `secret`                            VARCHAR(128) NOT NULL DEFAULT ''   COMMENT '客户端密钥',
  `name`                              VARCHAR(64)  NOT NULL              COMMENT '客户端名称',
  `status`                            TINYINT      NOT NULL DEFAULT 1    COMMENT '状态：0-禁用，1-启用',
  `access_token_validity_seconds`     INT          NOT NULL DEFAULT 7200 COMMENT '访问令牌有效期（秒）',
  `refresh_token_validity_seconds`   INT          NOT NULL DEFAULT 2592000 COMMENT '刷新令牌有效期（秒）',
  `scopes`                            VARCHAR(500) NOT NULL DEFAULT '[]' COMMENT '授权范围(JSON数组)',
  `authorized_grant_types`            VARCHAR(500) NOT NULL DEFAULT '[]' COMMENT '授权类型(JSON数组: password/refresh_token/authorization_code)',
  `create_time`                       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id`                        BIGINT       DEFAULT NULL          COMMENT '创建者ID',
  `update_time`                       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id`                        BIGINT       DEFAULT NULL          COMMENT '更新者ID',
  `del_flag`                          TINYINT      NOT NULL DEFAULT 0    COMMENT '删除标志：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_client_id` (`client_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='OAuth2 客户端表';

-- ========================================================================
-- OAuth2 访问令牌表 (t_oauth2_access_token)
-- ========================================================================
DROP TABLE IF EXISTS `t_oauth2_access_token`;
CREATE TABLE `t_oauth2_access_token` (
  `id`              BIGINT       NOT NULL              COMMENT '令牌ID',
  `access_token`    VARCHAR(64)  NOT NULL              COMMENT '访问令牌(UUID)',
  `refresh_token`   VARCHAR(64)  NOT NULL              COMMENT '刷新令牌(UUID)',
  `user_id`         BIGINT       NOT NULL              COMMENT '用户ID',
  `user_type`       TINYINT      NOT NULL              COMMENT '用户类型：1-会员，2-管理员',
  `user_info`       VARCHAR(1024) NOT NULL DEFAULT '{}' COMMENT '用户信息(JSON: nickname, deptId)',
  `client_id`       VARCHAR(64)  NOT NULL              COMMENT '客户端编号',
  `scopes`          VARCHAR(500) NOT NULL DEFAULT '[]' COMMENT '授权范围(JSON数组)',
  `expires_time`    DATETIME     NOT NULL              COMMENT '过期时间',
  `tenant_id`       BIGINT       NOT NULL DEFAULT 0    COMMENT '租户编号',
  `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id`      BIGINT       DEFAULT NULL          COMMENT '创建者ID',
  `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id`      BIGINT       DEFAULT NULL          COMMENT '更新者ID',
  `del_flag`        TINYINT      NOT NULL DEFAULT 0    COMMENT '删除标志：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_access_token` (`access_token`),
  KEY `idx_user_id` (`user_id`, `user_type`),
  KEY `idx_refresh_token` (`refresh_token`),
  KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='OAuth2 访问令牌表';

-- ========================================================================
-- OAuth2 刷新令牌表 (t_oauth2_refresh_token)
-- ========================================================================
DROP TABLE IF EXISTS `t_oauth2_refresh_token`;
CREATE TABLE `t_oauth2_refresh_token` (
  `id`              BIGINT       NOT NULL              COMMENT '令牌ID',
  `refresh_token`   VARCHAR(64)  NOT NULL              COMMENT '刷新令牌(UUID)',
  `user_id`         BIGINT       NOT NULL              COMMENT '用户ID',
  `user_type`       TINYINT      NOT NULL              COMMENT '用户类型：1-会员，2-管理员',
  `client_id`       VARCHAR(64)  NOT NULL              COMMENT '客户端编号',
  `scopes`          VARCHAR(500) NOT NULL DEFAULT '[]' COMMENT '授权范围(JSON数组)',
  `expires_time`    DATETIME     NOT NULL              COMMENT '过期时间',
  `tenant_id`       BIGINT       NOT NULL DEFAULT 0    COMMENT '租户编号',
  `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id`      BIGINT       DEFAULT NULL          COMMENT '创建者ID',
  `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id`      BIGINT       DEFAULT NULL          COMMENT '更新者ID',
  `del_flag`        TINYINT      NOT NULL DEFAULT 0    COMMENT '删除标志：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_refresh_token` (`refresh_token`),
  KEY `idx_user_id` (`user_id`, `user_type`),
  KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='OAuth2 刷新令牌表';

-- ========================================================================
-- 初始化 OAuth2 客户端数据
-- 管理后台登录固定使用 client_id = 'default'，访问令牌有效期 2 小时，刷新令牌 30 天
-- ========================================================================
INSERT IGNORE INTO `t_oauth2_client` (`id`, `client_id`, `secret`, `name`, `status`,
  `access_token_validity_seconds`, `refresh_token_validity_seconds`, `scopes`, `authorized_grant_types`)
VALUES (1, 'default', '', '管理后台默认客户端', 1, 7200, 2592000, '[]', '["password","refresh_token"]');
