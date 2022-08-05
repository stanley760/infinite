package io.adana.infinite.common.web.handler;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import io.adana.infinite.common.web.domain.consts.CommonConstant;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * @author sakura
 * @descprition
 * @function MybatisPlusFillHandler
 * @date 2022/7/24 22:16
 */
@Component("mybatisFieldFillHandler")
public class MybatisPlusFillHandler implements MetaObjectHandler {
    @Override
    public void insertFill(MetaObject metaObject) {
        this.strictInsertFill(metaObject, "createTime", LocalDateTime.class, LocalDateTime.now());
        this.strictInsertFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now());

        Object creatorId = metaObject.getValue("creatorId");
        Object creatorName = metaObject.getValue("creatorName");
        Object creatorDeptId = metaObject.getValue("creatorDeptId");
        if ( ObjectUtils.allNotNull(creatorId, creatorName, creatorDeptId)) {
            return;
        }

        this.strictInsertFill(metaObject, "creatorId", Long.class, CommonConstant.SYSTEM_USER_ID);
        this.strictInsertFill(metaObject, "creatorName", String.class, CommonConstant.SYSTEM_USER_NAME);
        this.strictInsertFill(metaObject, "creatorDeptId", Long.class, CommonConstant.SYSTEM_DEPT_ID);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        this.strictUpdateFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now());

        Object updaterId = metaObject.getValue("updaterId");
        Object updaterName = metaObject.getValue("updaterName");
        Object updaterDeptId = metaObject.getValue("updaterDeptId");
        if (ObjectUtils.allNotNull(updaterId, updaterName, updaterDeptId)) {
            return;
        }

        this.strictInsertFill(metaObject, "updaterId", Long.class, CommonConstant.SYSTEM_USER_ID);
        this.strictInsertFill(metaObject, "updaterName", String.class, CommonConstant.SYSTEM_USER_NAME);
        this.strictInsertFill(metaObject, "updaterDeptId", Long.class, CommonConstant.SYSTEM_DEPT_ID);
    }
}
