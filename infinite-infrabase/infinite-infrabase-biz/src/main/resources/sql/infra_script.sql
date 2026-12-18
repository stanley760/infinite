-- ----------------------------
-- Table structure for t_api_access_log
-- ----------------------------
DROP TABLE IF EXISTS `t_api_access_log`;
CREATE TABLE `t_api_access_log`
(
    `id`               bigint                                                        NOT NULL AUTO_INCREMENT COMMENT '日志主键',
    `trace_id`         varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci  NOT NULL DEFAULT '' COMMENT '链路追踪编号',
    `user_id`          bigint                                                        NOT NULL DEFAULT 0 COMMENT '用户编号',
    `user_type`        tinyint                                                       NOT NULL DEFAULT 0 COMMENT '用户类型',
    `application_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci  NOT NULL COMMENT '应用名',
    `request_method`   varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci  NOT NULL DEFAULT '' COMMENT '请求方法名',
    `request_url`      varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '请求地址',
    `request_params`   text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci         NULL COMMENT '请求参数',
    `response_body`    text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci         NULL COMMENT '响应结果',
    `user_ip`          varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci  NOT NULL COMMENT '用户 IP',
    `user_agent`       varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '浏览器 UA',
    `operate_module`   varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '操作模块',
    `operate_name`     varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '操作名',
    `operate_type`     tinyint NULL DEFAULT 0   COMMENT '操作分类',
    `begin_time`       datetime                                                      NOT NULL COMMENT '开始请求时间',
    `end_time`         datetime                                                      NOT NULL COMMENT '结束请求时间',
    `duration`         int                                                           NOT NULL COMMENT '执行时长',
    `result_code`      int                                                           NOT NULL DEFAULT 0 COMMENT '结果码',
    `result_msg`       varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '结果提示',
    `creatorId`        varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
    `create_time`      datetime                                                      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updaterId`        varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
    `update_time`      datetime                                                      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `del_flag`         bit(1)                                                        NOT NULL DEFAULT b'0' COMMENT '是否删除',
    `tenant_id`        bigint                                                        NOT NULL DEFAULT 0 COMMENT '租户编号',
    PRIMARY KEY (`id`) USING BTREE,
    INDEX              `idx_create_time`(`create_time` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'API 访问日志表';
-- ----------------------------
-- Table structure for t_api_error_log
-- ----------------------------
DROP TABLE IF EXISTS `t_api_error_log`;
CREATE TABLE `t_api_error_log`
(
    `id`                           bigint                                                         NOT NULL AUTO_INCREMENT COMMENT '编号',
    `trace_id`                     varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci   NOT NULL COMMENT '链路追踪编号',
    `user_id`                      bigint                                                         NOT NULL DEFAULT 0 COMMENT '用户编号',
    `user_type`                    tinyint                                                        NOT NULL DEFAULT 0 COMMENT '用户类型',
    `application_name`             varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci   NOT NULL COMMENT '应用名',
    `request_method`               varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci   NOT NULL COMMENT '请求方法名',
    `request_url`                  varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci  NOT NULL COMMENT '请求地址',
    `request_params`               varchar(8000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '请求参数',
    `user_ip`                      varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci   NOT NULL COMMENT '用户 IP',
    `user_agent`                   varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci  NOT NULL COMMENT '浏览器 UA',
    `exception_time`               datetime                                                       NOT NULL COMMENT '异常发生时间',
    `exception_name`               varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci  NOT NULL DEFAULT '' COMMENT '异常名',
    `exception_message`            text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '异常导致的消息',
    `exception_root_cause_message` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '异常导致的根消息',
    `exception_stack_trace`        text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '异常的栈轨迹',
    `exception_class_name`         varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci  NOT NULL COMMENT '异常发生的类全名',
    `exception_file_name`          varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci  NOT NULL COMMENT '异常发生的类文件',
    `exception_method_name`        varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci  NOT NULL COMMENT '异常发生的方法名',
    `exception_line_number`        int                                                            NOT NULL COMMENT '异常发生的方法所在行',
    `process_status`               tinyint                                                        NOT NULL COMMENT '处理状态',
    `process_time`                 datetime NULL DEFAULT NULL COMMENT '处理时间',
    `process_user_id`              int NULL DEFAULT 0 COMMENT '处理用户编号',
    `creator`                      varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
    `create_time`                  datetime                                                       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updater`                      varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
    `update_time`                  datetime                                                       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`                      bit(1)                                                         NOT NULL DEFAULT b'0' COMMENT '是否删除',
    `tenant_id`                    bigint                                                         NOT NULL DEFAULT 0 COMMENT '租户编号',
    PRIMARY KEY (`id`) USING BTREE,
    INDEX                          `idx_create_time`(`create_time` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '系统异常日志';

-- ========================================================================
-- 文件信息表
-- ========================================================================
CREATE TABLE `t_file_info`
(
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '文件ID',
    `file_name`   VARCHAR(255) NOT NULL COMMENT '原始文件名',
    `file_path`   VARCHAR(512) NOT NULL COMMENT '存储路径',
    `file_size`   BIGINT       NOT NULL DEFAULT 0 COMMENT '文件大小(字节)',
    `file_ext`    VARCHAR(32)           DEFAULT NULL COMMENT '文件扩展名',
    `md5`         VARCHAR(64)           DEFAULT NULL COMMENT '文件MD5',
    `creator_id`  BIGINT                DEFAULT NULL COMMENT '创建者ID',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updater_id`  BIGINT                DEFAULT NULL COMMENT '更新者ID',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `del_flag`    TINYINT      NOT NULL DEFAULT 0 COMMENT '删除标志：0-未删除，1-已删除',
    `tenant_id`   BIGINT       NOT NULL DEFAULT 0 COMMENT '租户编号',
    PRIMARY KEY (`id`),
    KEY           `idx_md5` (`md5`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='文件信息表';

-- =====================================================
-- 短信渠道/模板/发送日志（infinite-infrabase）
-- 参照 yudao system_sms_channel/template/log 三表设计：
--   渠道 = 某厂商账号维度配置（凭据 Jasypt ENC() 加密存储）；
--   模板 = 业务编码 → 厂商模板ID 映射（内容仅预览用，真实内容由厂商侧审核）；
--   日志 = 每次发送落库（验证码场景参数脱敏）。管理端 CRUD 热生效。
-- =====================================================

CREATE TABLE IF NOT EXISTS `t_infra_sms_channel` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '渠道ID',
    `name`         VARCHAR(64)  NOT NULL                COMMENT '渠道名称（如：生产-阿里云）',
    `provider`     VARCHAR(16)  NOT NULL                COMMENT '厂商：mock / aliyun / tencent',
    `api_key`      VARCHAR(256) NOT NULL                COMMENT '凭据（阿里AK / 腾讯SecretId；密文存 ENC(...) 形式）',
    `api_secret`   VARCHAR(256) NOT NULL                COMMENT '密钥（阿里SK / 腾讯SecretKey；密文存 ENC(...) 形式）',
    `sdk_app_id`   VARCHAR(64)  DEFAULT NULL            COMMENT '腾讯云 SdkAppId（仅腾讯）',
    `sign_name`    VARCHAR(64)  NOT NULL                COMMENT '短信签名',
    `callback_url` VARCHAR(256) DEFAULT NULL            COMMENT '状态回执地址（预留）',
    `status`       TINYINT      NOT NULL DEFAULT 1      COMMENT '状态：0-停用，1-启用',
    `remark`       VARCHAR(256) DEFAULT NULL            COMMENT '备注',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `creator`      VARCHAR(64)  DEFAULT NULL,
    `updater`      VARCHAR(64)  DEFAULT NULL,
    `deleted`      TINYINT      NOT NULL DEFAULT 0      COMMENT '删除标志：0-未删除，1-已删除',
    PRIMARY KEY (`id`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='短信渠道';

CREATE TABLE IF NOT EXISTS `t_infra_sms_template` (
    `id`                   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '模板ID',
    `name`                 VARCHAR(64)  NOT NULL                COMMENT '模板名称',
    `code`                 VARCHAR(64)  NOT NULL                COMMENT '业务编码（唯一，对应 SmsSceneEnum.templateCode）',
    `channel_id`           BIGINT       NOT NULL                COMMENT '所属渠道（t_infra_sms_channel.id）',
    `provider_template_id` VARCHAR(64)  NOT NULL                COMMENT '厂商侧模板ID（阿里 SMS_xxx / 腾讯 1234567）',
    `content`              VARCHAR(512) NOT NULL                COMMENT '模板内容（占位符 {code}，仅预览对齐用，真实内容以厂商审核版为准）',
    `params`               VARCHAR(256) NOT NULL DEFAULT '[]'   COMMENT '参数名列表(JSON数组，如 ["code"]，与 content 占位符一致）',
    `status`               TINYINT      NOT NULL DEFAULT 1      COMMENT '状态：0-停用，1-启用',
    `remark`               VARCHAR(256) DEFAULT NULL,
    `create_time`          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `creator`              VARCHAR(64)  DEFAULT NULL,
    `updater`              VARCHAR(64)  DEFAULT NULL,
    `deleted`              TINYINT      NOT NULL DEFAULT 0      COMMENT '删除标志：0-未删除，1-已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_code` (`code`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='短信模板';

CREATE TABLE IF NOT EXISTS `t_infra_sms_log` (
    `id`          BIGINT       NOT NULL                   COMMENT '日志ID',
    `channel_id`  BIGINT       NOT NULL                COMMENT '发送渠道',
    `template_id` BIGINT       NOT NULL                COMMENT '短信模板',
    `mobile`      VARCHAR(16)  NOT NULL                COMMENT '手机号',
    `params`      VARCHAR(512) NOT NULL                COMMENT '渲染参数(JSON；验证码场景脱敏为 ***)',
    `api_code`    VARCHAR(64)  DEFAULT NULL            COMMENT '厂商返回码（成功 OK）',
    `api_msg`     VARCHAR(256) DEFAULT NULL            COMMENT '厂商返回信息',
    `send_status` TINYINT      NOT NULL DEFAULT 0      COMMENT '发送状态：0-失败，1-成功',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `creator`     VARCHAR(64)  DEFAULT NULL,
    `deleted`     TINYINT      NOT NULL DEFAULT 0      COMMENT '删除标志：0-未删除，1-已删除',
    PRIMARY KEY (`id`),
    KEY `idx_mobile` (`mobile`),
    KEY `idx_template` (`template_id`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='短信发送日志';

-- =====================================================
-- 种子数据：mock 渠道 + 四个场景模板（开发环境零配置；生产替换为真实渠道与厂商模板ID）
-- =====================================================
INSERT IGNORE INTO `t_infra_sms_channel` (`id`, `name`, `provider`, `api_key`, `api_secret`, `sign_name`, `status`, `remark`)
VALUES (1, '开发-Mock', 'mock', 'mock-key', 'mock-secret', 'Infinite平台', 1, '种子渠道：仅日志不真实发送');

INSERT IGNORE INTO `t_infra_sms_template` (`id`, `name`, `code`, `channel_id`, `provider_template_id`, `content`, `params`, `status`)
VALUES
    (1, '管理员登录验证码', 'admin_login_captcha',          1, 'MOCK_LOGIN',          '您的登录验证码是{code}，10分钟内有效', '["code"]', 1),
    (2, '管理员重置密码验证码', 'admin_reset_password_captcha', 1, 'MOCK_RESET',          '您的重置密码验证码是{code}，10分钟内有效', '["code"]', 1),
    (3, '会员登录验证码',   'member_login_captcha',        1, 'MOCK_MEMBER_LOGIN',   '您的登录验证码是{code}，10分钟内有效', '["code"]', 1),
    (4, '会员重置密码验证码', 'member_reset_password_captcha', 1, 'MOCK_MEMBER_RESET',   '您的验证码是{code}，10分钟内有效', '["code"]', 1);

-- =====================================================
-- 社交用户表（infinite-infrabase）
-- 对标 yudao SocialUserDO，存储第三方平台返回的用户信息
-- =====================================================
CREATE TABLE IF NOT EXISTS `t_infra_social_user` (
    `id`              BIGINT       NOT NULL                COMMENT '主键（definedId 分布式ID）',
    `type`            TINYINT      NOT NULL                COMMENT '社交平台类型（10=Gitee,20=钉钉,30=企微,31=微信MP,32=微信开放,34=微信小程序）',
    `openid`          VARCHAR(128) NOT NULL                COMMENT '社交用户 openid',
    `token`           VARCHAR(512) DEFAULT NULL             COMMENT '访问令牌',
    `raw_token_info`  TEXT         DEFAULT NULL             COMMENT '原始令牌信息（JSON）',
    `nickname`        VARCHAR(128) DEFAULT NULL             COMMENT '昵称',
    `avatar`          VARCHAR(512) DEFAULT NULL             COMMENT '头像 URL',
    `raw_user_info`   TEXT         DEFAULT NULL             COMMENT '原始用户信息（JSON）',
    `code`           VARCHAR(128) DEFAULT NULL             COMMENT '授权码（二次查询用）',
    `state`           VARCHAR(128) DEFAULT NULL             COMMENT 'state',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `creator_id`      BIGINT       DEFAULT NULL             COMMENT '创建者ID',
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `updater_id`      BIGINT       DEFAULT NULL             COMMENT '更新者ID',
    `del_flag`        TINYINT      NOT NULL DEFAULT 0       COMMENT '删除标志：0-未删除，1-已删除',
    PRIMARY KEY (`id`),
    -- 同平台同 openid 唯一
    UNIQUE KEY `uk_type_openid` (`type`, `openid`),
    -- code + state 二次查询
    KEY `idx_type_code_state` (`type`, `code`, `state`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='社交用户表';

-- =====================================================
-- 社交用户绑定表（infinite-infrabase）
-- 关联社交用户与本地系统用户
-- =====================================================
CREATE TABLE IF NOT EXISTS `t_infra_social_user_bind` (
    `id`              BIGINT  NOT NULL                   COMMENT '主键（definedId 分布式ID）',
    `user_id`         BIGINT  NOT NULL                COMMENT '本地用户编号',
    `user_type`       TINYINT NOT NULL                COMMENT '用户类型（1=会员,2=管理员）',
    `social_user_id`  BIGINT  NOT NULL                COMMENT '社交用户编号',
    `social_type`     TINYINT NOT NULL                COMMENT '社交平台类型',
    `create_time`     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `creator_id`      BIGINT       DEFAULT NULL       COMMENT '创建者ID',
    `update_time`     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `updater_id`      BIGINT       DEFAULT NULL       COMMENT '更新者ID',
    `del_flag`        TINYINT      NOT NULL DEFAULT 0 COMMENT '删除标志：0-未删除，1-已删除',
    PRIMARY KEY (`id`),
    -- 同用户同类型仅能绑定一个社交用户
    UNIQUE KEY `uk_user_type_social` (`user_id`, `user_type`, `social_type`),
    -- 通过社交用户反查本地用户
    KEY `idx_social_user` (`user_type`, `social_user_id`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='社交用户绑定表';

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
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='登录日志表';
