-- ----------------------------
-- Table structure for t_operate_log
-- ----------------------------
DROP TABLE IF EXISTS `t_operate_log`;
CREATE TABLE `t_operate_log`
(
    `id`             bigint                                                         NOT NULL AUTO_INCREMENT COMMENT '日志主键',
    `trace_id`       varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci   NOT NULL DEFAULT '' COMMENT '链路追踪编号',
    `user_id`        bigint                                                         NOT NULL COMMENT '用户编号',
    `user_type`      tinyint                                                        NOT NULL DEFAULT 0 COMMENT '用户类型',
    `type`           varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci   NOT NULL COMMENT '操作模块类型',
    `sub_type`       varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci   NOT NULL COMMENT '操作名',
    `biz_id`         bigint                                                         NOT NULL COMMENT '操作数据模块编号',
    `action`         varchar(2000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '操作内容',
    `success`        bit(1)                                                         NOT NULL DEFAULT b'1' COMMENT '操作结果',
    `extra`          varchar(2000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '拓展字段',
    `request_method` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci   NULL     DEFAULT '' COMMENT '请求方法名',
    `request_url`    varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci  NULL     DEFAULT '' COMMENT '请求地址',
    `user_ip`        varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci   NULL     DEFAULT NULL COMMENT '用户 IP',
    `user_agent`     varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci  NULL     DEFAULT NULL COMMENT '浏览器 UA',
    `creator_id`     BIGINT                                                                  DEFAULT NULL COMMENT '创建者ID',
    `create_time`    DATETIME                                                       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updater_id`     BIGINT                                                                  DEFAULT NULL COMMENT '更新者ID',
    `update_time`    DATETIME                                                       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `del_flag`       TINYINT                                                        NOT NULL DEFAULT 0 COMMENT '删除标志：0-未删除，1-已删除',
    `tenant_id`      bigint                                                         NOT NULL DEFAULT 0 COMMENT '租户编号',
    PRIMARY KEY (`id`) USING BTREE,
    INDEX `idx_user_id` (`user_id` ASC) USING BTREE,
    INDEX `idx_create_time` (`create_time` ASC) USING BTREE
) ENGINE = InnoDB
  CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '操作日志记录';
-- ========================================================================
-- OAuth2 数据库表结构设计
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
-- 【已废弃】access token 已 JWT 化（RS256 本地验签，无状态，不落库），见 docs/plan/jwt-local-verification.md
-- 保留建表语句仅供历史环境参考，新环境不再创建/写入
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
                                          `family_id`       VARCHAR(64)  NOT NULL              COMMENT '令牌族ID（rotation 重用检测：同族历次轮换共享）',
                                          `rotated`         TINYINT      NOT NULL DEFAULT 0    COMMENT '是否已轮换：0-未轮换，1-已轮换（再次使用判定泄露）',
                                          `tenant_id`       BIGINT       NOT NULL DEFAULT 0    COMMENT '租户编号',
                                          `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                          `creator_id`      BIGINT       DEFAULT NULL          COMMENT '创建者ID',
                                          `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                          `updater_id`      BIGINT       DEFAULT NULL          COMMENT '更新者ID',
                                          `del_flag`        TINYINT      NOT NULL DEFAULT 0    COMMENT '删除标志：0-未删除，1-已删除',
                                          PRIMARY KEY (`id`),
                                          UNIQUE KEY `uk_refresh_token` (`refresh_token`),
                                          KEY `idx_user_id` (`user_id`, `user_type`),
                                          KEY `idx_family_id` (`family_id`),
                                          KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='OAuth2 刷新令牌表';

-- ========================================================================
-- 初始化 OAuth2 客户端数据
-- 管理后台登录固定使用 client_id = 'default'，访问令牌有效期 2 小时，刷新令牌 30 天
-- ========================================================================
INSERT IGNORE INTO `t_oauth2_client` (`id`, `client_id`, `secret`, `name`, `status`,
                                      `access_token_validity_seconds`, `refresh_token_validity_seconds`, `scopes`, `authorized_grant_types`)
VALUES (1, 'default', '', '管理后台默认客户端', 1, 7200, 2592000, '[]', '["password","refresh_token"]');

-- ========================================================================
-- 租户表 (t_tenant)
-- 全局表，不区分租户（租户表本身不能用 tenant_id 隔离自己）
-- ========================================================================
DROP TABLE IF EXISTS `t_tenant`;
CREATE TABLE `t_tenant` (
  `id`               BIGINT       NOT NULL              COMMENT '租户ID',
  `name`             VARCHAR(30)  NOT NULL              COMMENT '租户名',
  `code`             VARCHAR(32)  NOT NULL DEFAULT ''    COMMENT '租户编码（登录页识别用；小写字母/数字/中划线，全局唯一，创建后不可修改）',
  `contact_user_id`  BIGINT       DEFAULT NULL          COMMENT '联系人用户编号',
  `contact_name`     VARCHAR(30)  NOT NULL DEFAULT ''   COMMENT '联系人',
  `contact_mobile`   VARCHAR(11)  DEFAULT NULL          COMMENT '联系手机',
  `status`           TINYINT      NOT NULL DEFAULT 1    COMMENT '租户状态：0-禁用，1-启用',
  `websites`         VARCHAR(500) DEFAULT NULL          COMMENT '绑定域名列表(JSON数组)；已废弃，域名改由 t_tenant_domain 维护',
  `package_id`       BIGINT       NOT NULL DEFAULT 0    COMMENT '租户套餐编号，0=系统内置租户',
  `register_type`    TINYINT      NOT NULL DEFAULT 0    COMMENT '注册策略：0-开放注册，1-关闭注册（仅管理员创建账号）',
  `expire_time`      DATETIME     NOT NULL              COMMENT '过期时间',
  `account_count`    INT          NOT NULL DEFAULT 0    COMMENT '账号数量上限',
  `create_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id`       BIGINT       DEFAULT NULL          COMMENT '创建者ID',
  `update_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id`       BIGINT       DEFAULT NULL          COMMENT '更新者ID',
  `del_flag`         TINYINT      NOT NULL DEFAULT 0    COMMENT '删除标志：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`),
  UNIQUE KEY `uk_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='租户表';

-- 系统内置租户：初始化数据中的用户、角色、菜单的 tenant_id 均为 0，归属该租户
INSERT IGNORE INTO `t_tenant` (`id`, `name`, `code`, `contact_name`, `status`, `package_id`, `register_type`, `expire_time`, `account_count`)
VALUES (0, 'Infinite', 'system', '系统管理员', 1, 0, 0, '2099-12-31 23:59:59', 0);

-- ========================================================================
-- 租户域名表 (t_tenant_domain)
-- 全局表，不区分租户。一个域名只能绑定一个租户（uk_domain）；
-- 登录页按访问域名识别租户时查询本表。
-- ========================================================================
DROP TABLE IF EXISTS `t_tenant_domain`;
CREATE TABLE `t_tenant_domain` (
  `id`          BIGINT       NOT NULL              COMMENT '主键',
  `tenant_id`   BIGINT       NOT NULL              COMMENT '租户编号',
  `domain`      VARCHAR(255) NOT NULL              COMMENT '绑定域名（小写，不含协议与端口）',
  `type`        TINYINT      NOT NULL DEFAULT 1    COMMENT '域名类型：1-自定义域名',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id`  BIGINT       DEFAULT NULL          COMMENT '创建者ID',
  `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id`  BIGINT       DEFAULT NULL          COMMENT '更新者ID',
  `del_flag`    TINYINT      NOT NULL DEFAULT 0    COMMENT '删除标志：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_domain` (`domain`),
  KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='租户域名表';

-- ========================================================================
-- 租户套餐表 (t_tenant_package)
-- 全局表，不区分租户（套餐由 SaaS 平台统一定义，所有租户共享套餐池）
-- ========================================================================
DROP TABLE IF EXISTS `t_tenant_package`;
CREATE TABLE `t_tenant_package` (
  `id`           BIGINT       NOT NULL              COMMENT '套餐ID',
  `name`         VARCHAR(30)  NOT NULL              COMMENT '套餐名',
  `status`       TINYINT      NOT NULL DEFAULT 1    COMMENT '套餐状态：0-禁用，1-启用',
  `remark`       VARCHAR(500) DEFAULT NULL          COMMENT '备注',
  `menu_ids`     VARCHAR(2000) NOT NULL DEFAULT '[]' COMMENT '关联的菜单编号(JSON数组)',
  `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `creator_id`   BIGINT       DEFAULT NULL          COMMENT '创建者ID',
  `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `updater_id`   BIGINT       DEFAULT NULL          COMMENT '更新者ID',
  `del_flag`     TINYINT      NOT NULL DEFAULT 0    COMMENT '删除标志：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='租户套餐表';

-- 默认套餐：包含租户可用的菜单（不含菜单管理、租户管理、套餐管理这些平台专属菜单）
INSERT IGNORE INTO `t_tenant_package` (`id`, `name`, `status`, `remark`, `menu_ids`)
VALUES (1, '标准版', 1, '租户默认套餐：工作台与系统管理下的用户、角色、部门、岗位及个人中心',
        '[1, 10, 11, 12, 14, 15, 20, 110, 111, 112]');
