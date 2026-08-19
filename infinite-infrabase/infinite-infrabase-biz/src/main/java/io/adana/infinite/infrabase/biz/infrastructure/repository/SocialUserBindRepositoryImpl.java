package io.adana.infinite.infrabase.biz.infrastructure.repository;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.infrabase.biz.domain.model.entity.SocialUserBind;
import io.adana.infinite.infrabase.biz.domain.repository.SocialUserBindRepository;
import io.adana.infinite.infrabase.biz.infrastructure.mapper.SocialUserBindMapper;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.SocialUserBindEntity;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * 社交用户绑定仓储实现
 *
 * <p>遵循 {@code UserRoleRepositoryImpl} 同源设计： {@code save()} 始终执行 insert（delete-before-insert 模式由
 * {@code SocialUserDomainService} 编排）； 领域实体无 id，PO 层自行管理自增主键。
 *
 * @author stanley
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class SocialUserBindRepositoryImpl implements SocialUserBindRepository {

    private final SocialUserBindMapper socialUserBindMapper;

    @Override
    public boolean save(SocialUserBind bind) {
        SocialUserBindEntity entity = toEntity(bind);
        return socialUserBindMapper.insert(entity) > 0;
    }

    @Override
    public Optional<SocialUserBind> findByUserIdAndUserTypeAndSocialType(
            Long userId, Integer userType, Integer socialType) {
        QueryWrapper qw =
                QueryWrapper.create()
                        .where("user_id = ?", userId)
                        .and("user_type = ?", userType)
                        .and("social_type = ?", socialType);
        SocialUserBindEntity entity = socialUserBindMapper.selectOneByQuery(qw);
        return Optional.ofNullable(entity).map(this::toDomain);
    }

    @Override
    public List<SocialUserBind> findAllByUserIdAndUserType(Long userId, Integer userType) {
        QueryWrapper qw =
                QueryWrapper.create().where("user_id = ?", userId).and("user_type = ?", userType);
        return socialUserBindMapper.selectListByQuery(qw).stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<SocialUserBind> findByUserTypeAndSocialUserId(
            Integer userType, Long socialUserId) {
        QueryWrapper qw =
                QueryWrapper.create()
                        .where("user_type = ?", userType)
                        .and("social_user_id = ?", socialUserId);
        SocialUserBindEntity entity = socialUserBindMapper.selectOneByQuery(qw);
        return Optional.ofNullable(entity).map(this::toDomain);
    }

    @Override
    public boolean deleteByUserTypeAndUserIdAndSocialType(
            Integer userType, Long userId, Integer socialType) {
        QueryWrapper qw =
                QueryWrapper.create()
                        .where("user_type = ?", userType)
                        .and("user_id = ?", userId)
                        .and("social_type = ?", socialType);
        return socialUserBindMapper.deleteByQuery(qw) > 0;
    }

    @Override
    public boolean deleteByUserTypeAndSocialUserId(Integer userType, Long socialUserId) {
        QueryWrapper qw =
                QueryWrapper.create()
                        .where("user_type = ?", userType)
                        .and("social_user_id = ?", socialUserId);
        return socialUserBindMapper.deleteByQuery(qw) > 0;
    }

    // ===== 转换（领域 ↔ PO，id 不映射到领域层） =====

    private SocialUserBindEntity toEntity(SocialUserBind bind) {
        SocialUserBindEntity entity = new SocialUserBindEntity();
        entity.setUserId(bind.getUserId());
        entity.setUserType(bind.getUserType());
        entity.setSocialUserId(bind.getSocialUserId());
        entity.setSocialType(bind.getSocialType());
        return entity;
    }

    private SocialUserBind toDomain(SocialUserBindEntity entity) {
        return new SocialUserBind(
                entity.getUserId(),
                entity.getUserType(),
                entity.getSocialUserId(),
                entity.getSocialType(),
                entity.getCreateTime());
    }
}
