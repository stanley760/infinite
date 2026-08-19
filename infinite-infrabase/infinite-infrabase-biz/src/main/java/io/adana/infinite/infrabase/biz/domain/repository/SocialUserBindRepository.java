package io.adana.infinite.infrabase.biz.domain.repository;

import io.adana.infinite.infrabase.biz.domain.model.entity.SocialUserBind;
import java.util.List;
import java.util.Optional;

/**
 * 社交用户绑定仓储接口
 *
 * @author stanley
 */
public interface SocialUserBindRepository {

    boolean save(SocialUserBind bind);

    Optional<SocialUserBind> findByUserIdAndUserTypeAndSocialType(
            Long userId, Integer userType, Integer socialType);

    /** 查询用户已绑定的全部社交账号（个人中心绑定列表） */
    List<SocialUserBind> findAllByUserIdAndUserType(Long userId, Integer userType);

    Optional<SocialUserBind> findByUserTypeAndSocialUserId(Integer userType, Long socialUserId);

    /** 删除用户在某社交平台上的绑定（换绑时用） */
    boolean deleteByUserTypeAndUserIdAndSocialType(
            Integer userType, Long userId, Integer socialType);

    /** 删除社交用户关联的所有绑定（社交用户换绑到其他本地用户时用） */
    boolean deleteByUserTypeAndSocialUserId(Integer userType, Long socialUserId);
}
