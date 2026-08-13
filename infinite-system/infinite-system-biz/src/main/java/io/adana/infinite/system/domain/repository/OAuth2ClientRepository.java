package io.adana.infinite.system.domain.repository;

import io.adana.infinite.system.domain.model.aggregate.OAuth2Client;
import java.util.Optional;

/**
 * OAuth2 客户端仓储接口
 *
 * @author stanley
 */
public interface OAuth2ClientRepository {

    Optional<OAuth2Client> findByClientId(String clientId);
}
