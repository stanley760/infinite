package io.adana.infinite.common.lock.factory;

import io.adana.infinite.common.dependencies.exception.Asserts;
import io.adana.infinite.common.lock.domain.DistributedLockProperties;
import io.adana.infinite.common.lock.exception.DistributedLockException;
import io.adana.infinite.common.lock.service.DistributedLockService;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author sakura
 * @description: create an entress to call
 * @datetime 2023-03-27 16:37
 * @version: 1.0
 */
@Slf4j
public class DistributedLockFactory implements InitializingBean {

    //
    private static final ConcurrentHashMap<Class<? extends DistributedLockService<?>>, DistributedLockService<?>> serviceCache = new ConcurrentHashMap<>();

    @Setter
    private DistributedLockProperties lockProperties;

    @Setter
    private List<DistributedLockService<?>> lockServices;

    // todo acquire

    // todo release


    @Override
    public void afterPropertiesSet() throws Exception {
        Asserts.isFalse(Objects.isNull(lockProperties)).throwException(DistributedLockException.PROPERITIES_NOT_BE_NULL);
        // todo
    }
}
