package io.adana.infinite.framework.cache.admin.report;

import io.adana.infinite.framework.common.system.cache.dto.CacheHeartbeatDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheInstanceRegisterDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheStatReportDTO;
import lombok.extern.slf4j.Slf4j;

/**
 * 无 Dubbo 时的降级实现：仅 debug 日志，不上报。
 *
 * @author stanley
 */
@Slf4j
public class NoopCacheAdminTransport implements CacheAdminTransport {

    @Override
    public void reportStat(CacheStatReportDTO dto) {
        log.debug("[cache-admin] no transport, stat dropped: app={}", dto.getAppName());
    }

    @Override
    public void registerInstances(CacheInstanceRegisterDTO dto) {
        log.debug("[cache-admin] no transport, register skipped: app={}", dto.getAppName());
    }

    @Override
    public void heartbeat(CacheHeartbeatDTO dto) {
        log.debug("[cache-admin] no transport, heartbeat skipped: app={}", dto.getAppName());
    }

    @Override
    public io.adana.infinite.framework.common.system.cache.dto.CacheOverrideListDTO fetchOverrides(
            String appName) {
        return null;
    }

    @Override
    public void registerNamespaces(
            io.adana.infinite.framework.common.system.cache.dto.CacheNamespaceRegisterDTO dto) {
        log.debug(
                "[cache-admin] no transport, namespace register skipped: app={}", dto.getAppName());
    }

    @Override
    public io.adana.infinite.framework.common.system.cache.dto.CachePolicyListDTO fetchPolicies(
            String appName) {
        return null;
    }
}
