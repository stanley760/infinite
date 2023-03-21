package io.adana.infinite.common.lock.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.imps.CuratorFrameworkState;
import org.apache.curator.framework.recipes.locks.InterProcessMutex;
import org.springframework.stereotype.Service;

/**
 * @author sakura
 * @date 2023-03-21 19:36
 */
@Slf4j
@RequiredArgsConstructor
@Service("zookeeperLockService")
public class ZookeeperLockServiceImpl implements DistributedLockService<InterProcessMutex>{

    private final CuratorFramework curator;

    @Override
    public InterProcessMutex acquire(String key, String value, long expireTime, long acquireLockTimeout) {
        CuratorFrameworkState state = curator.getState();

        return null;
    }

    @Override
    public Boolean release(String lockKey, String value, InterProcessMutex instance) {
        return null;
    }
}
