package io.adana.infinite.framework.cache.admin.report;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.system.cache.CacheAdminCommonApi;
import io.adana.infinite.framework.common.system.cache.dto.CacheHeartbeatDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheInstanceRegisterDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheStatReportDTO;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;

/**
 * Dubbo 上报实现。所有调用失败仅告警，不抛出、不重试风暴。
 *
 * @author stanley
 */
@Slf4j
public class DubboCacheAdminTransport implements CacheAdminTransport {

    @DubboReference(
            version = RpcConstant.SYSTEM_VERSION,
            group = RpcConstant.SYSTEM_GROUP,
            check = false,
            timeout = 3000)
    private CacheAdminCommonApi cacheAdminApi;

    @Override
    public void reportStat(CacheStatReportDTO dto) {
        try {
            cacheAdminApi.reportStat(dto);
        } catch (Throwable e) {
            log.warn("[cache-admin] report stat fail: {}", e.getMessage());
        }
    }

    @Override
    public void registerInstances(CacheInstanceRegisterDTO dto) {
        try {
            cacheAdminApi.registerInstances(dto);
        } catch (Throwable e) {
            log.warn("[cache-admin] register instances fail: {}", e.getMessage());
        }
    }

    @Override
    public void heartbeat(CacheHeartbeatDTO dto) {
        try {
            cacheAdminApi.heartbeat(dto);
        } catch (Throwable e) {
            log.warn("[cache-admin] heartbeat fail: {}", e.getMessage());
        }
    }

    @Override
    public io.adana.infinite.framework.common.system.cache.dto.CacheOverrideListDTO fetchOverrides(
            String appName) {
        try {
            return cacheAdminApi.fetchOverrides(appName).getData();
        } catch (Throwable e) {
            log.warn("[cache-admin] fetch overrides fail: {}", e.getMessage());
            return null;
        }
    }

    @Override
    public void registerNamespaces(
            io.adana.infinite.framework.common.system.cache.dto.CacheNamespaceRegisterDTO dto) {
        try {
            cacheAdminApi.registerNamespaces(dto);
        } catch (Throwable e) {
            log.warn("[cache-admin] register namespaces fail: {}", e.getMessage());
        }
    }

    @Override
    public io.adana.infinite.framework.common.system.cache.dto.CachePolicyListDTO fetchPolicies(
            String appName) {
        try {
            return cacheAdminApi.fetchPolicies(appName).getData();
        } catch (Throwable e) {
            log.warn("[cache-admin] fetch policies fail: {}", e.getMessage());
            return null;
        }
    }
}
