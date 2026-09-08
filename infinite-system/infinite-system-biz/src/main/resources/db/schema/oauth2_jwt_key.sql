-- ========================================================================
-- JWT 签名密钥表 (t_oauth2_jwt_key)
-- 集群共享：签发方（system）未配置 private-key 时，首次启动自动生成密钥并落库，
-- 多节点加载同一批启用密钥（重启不失效）。
-- 生产环境推荐 KMS/环境变量注入私钥（infinite.security.jwt.private-key），优先级更高。
-- 轮换：插入新密钥行（status=1）后重启切换签名密钥；旧密钥保持 status=1 继续在 JWKS
-- 发布（旧 token 验签不中断），待旧 token 全部过期后置 status=0 下线。
-- 唯一键为 (issuer, kid)：同一 issuer 允许多把启用密钥并存（轮换双活）。
-- 存量表迁移：
--   ALTER TABLE t_oauth2_jwt_key DROP INDEX uk_issuer,
--     ADD UNIQUE KEY uk_issuer_kid (issuer, kid);
-- ========================================================================
CREATE TABLE IF NOT EXISTS `t_oauth2_jwt_key` (
    `id`           BIGINT       NOT NULL              COMMENT '主键ID',
    `issuer`       VARCHAR(64)  NOT NULL              COMMENT '签发方标识（iss claim）',
    `kid`          VARCHAR(128) NOT NULL              COMMENT '密钥编号（JWS header kid，公钥指纹）',
    `private_key`  TEXT         NOT NULL              COMMENT 'RS256 私钥（PKCS#8 Base64，仅签发方持有）',
    `status`       TINYINT      NOT NULL DEFAULT 1    COMMENT '状态：0-停用，1-启用（轮换双活）',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `creator_id`   BIGINT       DEFAULT NULL          COMMENT '创建者ID',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `updater_id`   BIGINT       DEFAULT NULL          COMMENT '更新者ID',
    `del_flag`     TINYINT      NOT NULL DEFAULT 0    COMMENT '删除标志：0-未删除，1-已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_issuer_kid` (`issuer`, `kid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='JWT 签名密钥表（集群共享）';
