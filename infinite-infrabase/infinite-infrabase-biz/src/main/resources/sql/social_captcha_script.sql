-- =====================================================
-- 社交用户表（infinite-infrabase）
-- 对标 yudao SocialUserDO，存储第三方平台返回的用户信息
-- =====================================================
CREATE TABLE IF NOT EXISTS `t_infra_social_user` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `type`            TINYINT      NOT NULL                COMMENT '社交平台类型（10=Gitee,20=钉钉,30=企微,31=微信MP,32=微信开放,34=微信小程序）',
    `openid`          VARCHAR(128) NOT NULL                COMMENT '社交用户 openid',
    `token`           VARCHAR(512) DEFAULT NULL             COMMENT '访问令牌',
    `raw_token_info`  TEXT         DEFAULT NULL             COMMENT '原始令牌信息（JSON）',
    `nickname`        VARCHAR(128) DEFAULT NULL             COMMENT '昵称',
    `avatar`          VARCHAR(512) DEFAULT NULL             COMMENT '头像 URL',
    `raw_user_info`   TEXT         DEFAULT NULL             COMMENT '原始用户信息（JSON）',
    `code`           VARCHAR(128) DEFAULT NULL             COMMENT '授权码（二次查询用）',
    `state`           VARCHAR(128) DEFAULT NULL             COMMENT 'state',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `creator`         VARCHAR(64)  DEFAULT '',
    `updater`         VARCHAR(64)  DEFAULT '',
    `deleted`         TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    -- 同平台同 openid 唯一
    UNIQUE KEY `uk_type_openid` (`type`, `openid`),
    -- code + state 二次查询
    KEY `idx_type_code_state` (`type`, `code`, `state`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社交用户表';

-- =====================================================
-- 社交用户绑定表（infinite-infrabase）
-- 关联社交用户与本地系统用户
-- =====================================================
CREATE TABLE IF NOT EXISTS `t_infra_social_user_bind` (
    `id`              BIGINT  NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`         BIGINT  NOT NULL                COMMENT '本地用户编号',
    `user_type`       TINYINT NOT NULL                COMMENT '用户类型（1=会员,2=管理员）',
    `social_user_id`  BIGINT  NOT NULL                COMMENT '社交用户编号',
    `social_type`     TINYINT NOT NULL                COMMENT '社交平台类型',
    `create_time`     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `creator`         VARCHAR(64) DEFAULT '',
    `updater`         VARCHAR(64) DEFAULT '',
    `deleted`         TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    -- 同用户同类型仅能绑定一个社交用户
    UNIQUE KEY `uk_user_type_social` (`user_id`, `user_type`, `social_type`),
    -- 通过社交用户反查本地用户
    KEY `idx_social_user` (`user_type`, `social_user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社交用户绑定表';

-- =====================================================
-- 登录日志表（infinite-infrabase）
-- Kafka 异步消费落库，不阻塞登录主流程
-- =====================================================
CREATE TABLE IF NOT EXISTS `t_infra_login_log` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`         BIGINT       DEFAULT NULL             COMMENT '用户编号（登录失败可能为 null）',
    `user_type`       TINYINT      NOT NULL                COMMENT '用户类型（1=会员,2=管理员）',
    `username`       VARCHAR(64)  NOT NULL                COMMENT '用户名（登录账号/手机号）',
    `log_type`        TINYINT      NOT NULL                COMMENT '登录方式（100=密码,101=短信,102=社交,200=注销）',
    `success`         TINYINT      NOT NULL                COMMENT '是否成功（1=成功,0=失败）',
    `fail_reason`     VARCHAR(256) DEFAULT NULL             COMMENT '失败原因',
    `client_ip`       VARCHAR(64)  DEFAULT NULL             COMMENT '客户端 IP',
    `user_agent`      VARCHAR(512) DEFAULT NULL             COMMENT 'User-Agent',
    `login_time`      DATETIME     NOT NULL                COMMENT '登录时间',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_user` (`user_id`, `user_type`),
    KEY `idx_username` (`username`),
    KEY `idx_login_time` (`login_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='登录日志表';
