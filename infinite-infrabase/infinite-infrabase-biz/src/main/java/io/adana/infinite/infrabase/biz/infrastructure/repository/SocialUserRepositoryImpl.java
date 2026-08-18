package io.adana.infinite.infrabase.biz.infrastructure.repository;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.SocialUser;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.SocialUserId;
import io.adana.infinite.infrabase.biz.domain.repository.SocialUserRepository;
import io.adana.infinite.infrabase.biz.infrastructure.converter.SocialUserConverter;
import io.adana.infinite.infrabase.biz.infrastructure.mapper.SocialUserMapper;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.SocialUserEntity;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * 社交用户仓储实现
 *
 * @author stanley
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class SocialUserRepositoryImpl implements SocialUserRepository {

    private final SocialUserMapper socialUserMapper;
    private final SocialUserConverter socialUserConverter;

    @Override
    public boolean save(SocialUser socialUser) {
        SocialUserEntity entity = socialUserConverter.toEntity(socialUser);
        boolean result;
        if (entity.getId() == null) {
            int count = socialUserMapper.insert(entity);
            socialUser.assignId(new SocialUserId(entity.getId()));
            result = count > 0;
        } else {
            int update = socialUserMapper.update(entity);
            result = update > 0;
        }
        return result;
    }

    @Override
    public Optional<SocialUser> findById(SocialUserId id) {
        return findByIdValue(id.getValue());
    }

    @Override
    public Optional<SocialUser> findByIdValue(Long socialUserId) {
        QueryWrapper qw = QueryWrapper.create().where("id = ?", socialUserId);
        SocialUserEntity entity = socialUserMapper.selectOneByQuery(qw);
        return Optional.ofNullable(entity).map(socialUserConverter::toDomain);
    }

    @Override
    public Optional<SocialUser> findByTypeAndOpenid(Integer type, String openid) {
        QueryWrapper qw = QueryWrapper.create().where("type = ?", type).and("openid = ?", openid);
        SocialUserEntity entity = socialUserMapper.selectOneByQuery(qw);
        return Optional.ofNullable(entity).map(socialUserConverter::toDomain);
    }

    @Override
    public Optional<SocialUser> findByTypeAndCodeAndState(Integer type, String code, String state) {
        QueryWrapper qw =
                QueryWrapper.create()
                        .where("type = ?", type)
                        .and("code = ?", code)
                        .and("state = ?", state);
        SocialUserEntity entity = socialUserMapper.selectOneByQuery(qw);
        return Optional.ofNullable(entity).map(socialUserConverter::toDomain);
    }
}
