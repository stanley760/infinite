package io.adana.infinite.system.rpc.oauth2;

import io.adana.infinite.system.infrastructure.security.JwtKeyManager;
import jakarta.annotation.security.PermitAll;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * JWKS 公钥端点（只读）
 *
 * <p>暴露 RS256 公钥集合（JWKS 格式），供校验方（网关 / security-starter）拉取缓存与 kid 轮换定位。 路径不挂 /admin-api
 * 前缀（包不匹配前缀规则），校验方直连本服务访问，如 {@code http://infinite-system:9001/rpc-api/system/oauth2/jwks}。
 *
 * @author stanley
 */
@RestController
@RequiredArgsConstructor
public class OAuth2JwksController {

    private final JwtKeyManager jwtKeyManager;

    /** {@code GET /rpc-api/system/oauth2/jwks} — 公钥集合（仅公钥，无私钥信息） */
    @GetMapping(value = "/rpc-api/system/oauth2/jwks", produces = MediaType.APPLICATION_JSON_VALUE)
    @PermitAll
    public String jwks() {
        return jwtKeyManager.jwkSet().toString();
    }
}
