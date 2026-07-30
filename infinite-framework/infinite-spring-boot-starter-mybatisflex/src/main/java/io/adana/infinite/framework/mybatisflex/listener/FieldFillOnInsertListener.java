package io.adana.infinite.framework.mybatisflex.listener;

import com.mybatisflex.annotation.InsertListener;
import io.adana.infinite.framework.mybatisflex.domain.BaseEntity;
import io.adana.infinite.security.util.SecurityFrameworkUtil;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-07-30 15:55
 */
@Component
public class FieldFillOnInsertListener implements InsertListener {

    @Override
    public void onInsert(Object entity) {
        BaseEntity<?> base = (BaseEntity<?>) entity;
        LocalDateTime current = LocalDateTime.now();
        // 创建时间为空，则以当前时间为插入时间
        if (Objects.isNull(base.getCreateTime())) {
            base.setCreateTime(current);
        }
        // 更新时间为空，则以当前时间为更新时间
        if (Objects.isNull(base.getUpdateTime())) {
            base.setUpdateTime(current);
        }

        Long userId = SecurityFrameworkUtil.getLoginUserId();
        // 当前登录用户不为空，创建人为空，则当前登录用户为创建人
        if (Objects.nonNull(userId) && Objects.isNull(base.getCreatorId())) {
            base.setCreatorId(userId);
        }
        // 当前登录用户不为空，更新人为空，则当前登录用户为更新人
        if (Objects.nonNull(userId) && Objects.isNull(base.getUpdaterId())) {
            base.setUpdaterId(userId);
        }
    }
}
