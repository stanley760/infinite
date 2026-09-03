package io.adana.infinite.system.infrastructure.persistence.oauth2;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.mybatisflex.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * JWT 签名密钥实体（集群共享）
 *
 * <p>签发方未配置 private-key 时，首次启动自动生成并写入本表； 全集群节点按 issuer 加载同一把密钥。
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_oauth2_jwt_key", schema = "infinite")
public class OAuth2JwtKeyEntity extends BaseEntity<OAuth2JwtKeyEntity> {

    /** 签发方标识（iss claim） */
    @Column("issuer")
    private String issuer;

    /** 密钥编号（JWS header kid，公钥指纹） */
    @Column("kid")
    private String kid;

    /** RS256 私钥（PKCS#8 Base64，仅签发方持有） */
    @Column("private_key")
    private String privateKey;

    /** 状态：0-停用，1-启用（轮换预留） */
    @Column("status")
    private Integer status;
}
