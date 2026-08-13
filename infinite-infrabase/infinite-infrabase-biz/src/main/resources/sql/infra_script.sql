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
) ENGINE = InnoDB AUTO_INCREMENT = 36346 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'API 访问日志表';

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

