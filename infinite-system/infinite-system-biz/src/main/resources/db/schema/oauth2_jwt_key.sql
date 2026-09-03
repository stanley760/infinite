-- ========================================================================
-- JWT 签名密钥表 (t_oauth2_jwt_key)
-- 集群共享：签发方（system）未配置 private-key 时，首次启动自动生成密钥并落库，
-- 多节点通过唯一键竞争插入，全部节点加载同一把密钥（重启不失效）。
-- 生产环境推荐 KMS/环境变量注入私钥（infinite.security.jwt.private-key），优先级更高。
-- ========================================================================
CREATE TABLE IF NOT EXISTS `t_oauth2_jwt_key` (
    `id`           BIGINT       NOT NULL              COMMENT '主键ID',
    `issuer`       VARCHAR(64)  NOT NULL              COMMENT '签发方标识（iss claim）',
    `kid`          VARCHAR(128) NOT NULL              COMMENT '密钥编号（JWS header kid，公钥指纹）',
    `private_key`  TEXT         NOT NULL              COMMENT 'RS256 私钥（PKCS#8 Base64，仅签发方持有）',
    `status`       TINYINT      NOT NULL DEFAULT 1    COMMENT '状态：0-停用，1-启用（轮换预留）',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `creator_id`   BIGINT       DEFAULT NULL          COMMENT '创建者ID',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `updater_id`   BIGINT       DEFAULT NULL          COMMENT '更新者ID',
    `del_flag`     TINYINT      NOT NULL DEFAULT 0    COMMENT '删除标志：0-未删除，1-已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_issuer` (`issuer`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='JWT 签名密钥表（集群共享）';
