package io.adana.infinite.framework.mybatisflex.listener;

import com.mybatisflex.annotation.UpdateListener;
import io.adana.infinite.security.util.SecurityFrameworkUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.reflect.FieldUtils;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-07-30 17:28
 */
@Slf4j
@Component
public class FieldFillOnUpdateListener implements UpdateListener {
    @Override
    public void onUpdate(Object entity) {
        try {
            // 更新时间为空，则以当前时间为更新时间
            Object modifyTime = FieldUtils.readField(entity, "updateTime", true);
            if (Objects.isNull(modifyTime)) {
                FieldUtils.writeField(entity, "updateTime", LocalDateTime.now(), true);
            }
            // 当前登录用户不为空，更新人为空，则当前登录用户为更新人
            Object modifier = FieldUtils.readField(entity, "updaterId", true);
            Long userId = SecurityFrameworkUtil.getLoginUserId();
            if (Objects.nonNull(userId) && Objects.isNull(modifier)) {
                FieldUtils.writeField(entity, "updaterId", userId, true);
            }
        } catch (IllegalAccessException e) {
            log.error("getter or setter the field's value using by reflect, error:",e);
        }



    }
}
