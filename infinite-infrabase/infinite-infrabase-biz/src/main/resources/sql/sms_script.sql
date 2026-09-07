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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='短信渠道';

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='短信模板';

CREATE TABLE IF NOT EXISTS `t_infra_sms_log` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志ID',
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='短信发送日志';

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