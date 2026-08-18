package io.adana.infinite.infrabase.biz.domain.repository;

import io.adana.infinite.infrabase.biz.domain.model.aggregate.SocialUser;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.SocialUserId;
import java.util.Optional;

/**
 * 社交用户仓储接口
 *
 * @author stanley
 */
public interface SocialUserRepository {

    boolean save(SocialUser socialUser);

    Optional<SocialUser> findById(SocialUserId id);

    Optional<SocialUser> findByTypeAndOpenid(Integer type, String openid);

    Optional<SocialUser> findByTypeAndCodeAndState(Integer type, String code, String state);

    Optional<SocialUser> findByIdValue(Long socialUserId);
}
