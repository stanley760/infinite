-- ========================================================================
-- 文件信息表
-- ========================================================================
CREATE TABLE `t_file_info`
(
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '文件ID',
    `file_name`    VARCHAR(255) NOT NULL COMMENT '原始文件名',
    `file_path`    VARCHAR(512) NOT NULL COMMENT '存储路径',
    `file_size`    BIGINT       NOT NULL DEFAULT 0 COMMENT '文件大小(字节)',
    `file_ext`     VARCHAR(32)           DEFAULT NULL COMMENT '文件扩展名',
    `md5`          VARCHAR(64)           DEFAULT NULL COMMENT '文件MD5',
    `creator_id`   BIGINT                DEFAULT NULL COMMENT '创建者ID',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updater_id`   BIGINT                DEFAULT NULL COMMENT '更新者ID',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `del_flag`     TINYINT      NOT NULL DEFAULT 0 COMMENT '删除标志：0-未删除，1-已删除',
    `tenant_id`    BIGINT       NOT NULL DEFAULT 0 COMMENT '租户编号',
    PRIMARY KEY (`id`),
    KEY `idx_md5` (`md5`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='文件信息表';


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
