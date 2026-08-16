package io.adana.infinite.system.infrastructure.repository;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.domain.model.aggregate.OAuth2Client;
import io.adana.infinite.system.domain.repository.OAuth2ClientRepository;
import io.adana.infinite.system.infrastructure.converter.OAuth2TokenConverter;
import io.adana.infinite.system.infrastructure.mapper.OAuth2ClientMapper;
import io.adana.infinite.system.infrastructure.persistence.oauth2.OAuth2ClientEntity;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * OAuth2 客户端仓储实现
 *
 * <p>客户端为配置型数据，由 SQL 脚本初始化，此处仅提供按 clientId 查询。
 *
 * @author stanley
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class OAuth2ClientRepositoryImpl implements OAuth2ClientRepository {

    private final OAuth2ClientMapper oAuth2ClientMapper;
    private final OAuth2TokenConverter converter;

    @Override
    public Optional<OAuth2Client> findByClientId(String clientId) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("client_id = ?", clientId);
        OAuth2ClientEntity entity = oAuth2ClientMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(entity).map(converter::toClient);
    }
}
