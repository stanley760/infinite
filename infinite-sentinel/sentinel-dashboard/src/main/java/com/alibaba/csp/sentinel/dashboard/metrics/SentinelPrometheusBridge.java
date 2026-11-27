/*
 * Copyright 1999-2018 Alibaba Group Holding Ltd.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.alibaba.csp.sentinel.dashboard.metrics;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;

import com.alibaba.csp.sentinel.dashboard.datasource.entity.MetricEntity;
import com.alibaba.csp.sentinel.dashboard.discovery.AppManagement;
import com.alibaba.csp.sentinel.dashboard.repository.metric.MetricsRepository;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 将 Sentinel Dashboard 内存中的监控数据桥接为 Prometheus 指标。
 *
 * <p>Sentinel 原本只通过 {@code /metric/queryTopResourceMetric.json} 向 Vue UI 暴露指标，
 * 监控栈无法直接采集。本组件定期从 {@link MetricsRepository} 读取最近 60 秒的资源指标，
 * 计算平均 QPS / RT，并以长期存活的 Gauge 暴露到 {@code /actuator/prometheus}。
 *
 * <p>为防止标签基数爆炸，每个应用最多导出 20 个资源。
 */
@Component
public class SentinelPrometheusBridge {

    private static final Logger logger = LoggerFactory.getLogger(SentinelPrometheusBridge.class);

    /** 统计窗口：最近 60 秒（Sentinel 内存指标保留 5 分钟）。 */
    private static final long WINDOW_MS = 60_000L;
    /** 每个应用最多导出的资源数，控制基数。 */
    private static final int MAX_RESOURCES_PER_APP = 20;

    private final MetricsRepository<MetricEntity> metricStore;
    private final AppManagement appManagement;
    private final MeterRegistry meterRegistry;
    /** gauge 的持有者，key = 指标名|app|resource，保持引用避免被 GC。 */
    private final ConcurrentMap<String, AtomicLong> holders = new ConcurrentHashMap<>();

    public SentinelPrometheusBridge(MetricsRepository<MetricEntity> metricStore,
                                    AppManagement appManagement,
                                    MeterRegistry meterRegistry) {
        this.metricStore = metricStore;
        this.appManagement = appManagement;
        this.meterRegistry = meterRegistry;
    }

    @Scheduled(fixedDelayString = "${sentinel.metrics.export.interval-ms:15000}")
    public void export() {
        long now = System.currentTimeMillis();
        long from = now - WINDOW_MS;
        List<String> apps;
        try {
            apps = appManagement.getAppNames();
        } catch (Exception e) {
            logger.warn("[SentinelPrometheusBridge] failed to list apps: {}", e.toString());
            return;
        }
        if (apps == null || apps.isEmpty()) {
            return;
        }
        for (String app : apps) {
            List<String> resources;
            try {
                resources = metricStore.listResourcesOfApp(app);
            } catch (Exception e) {
                logger.warn("[SentinelPrometheusBridge] failed to list resources of {}: {}", app, e.toString());
                continue;
            }
            if (resources == null || resources.isEmpty()) {
                continue;
            }
            int limit = Math.min(resources.size(), MAX_RESOURCES_PER_APP);
            for (String resource : resources.subList(0, limit)) {
                try {
                    exportResource(app, resource, from, now);
                } catch (Exception e) {
                    logger.warn("[SentinelPrometheusBridge] failed to export {}/{}: {}", app, resource, e.toString());
                }
            }
        }
    }

    private void exportResource(String app, String resource, long from, long now) {
        List<MetricEntity> entities = metricStore.queryByAppAndResourceBetween(app, resource, from, now);
        if (entities == null || entities.isEmpty()) {
            return;
        }
        int n = entities.size();
        long pass = 0, block = 0, exception = 0, success = 0, rtSum = 0;
        for (MetricEntity e : entities) {
            pass += nvl(e.getPassQps());
            block += nvl(e.getBlockQps());
            exception += nvl(e.getExceptionQps());
            success += nvl(e.getSuccessQps());
            // rt = avgRt * successQps，累加后除以总 successQps 得到窗口平均 RT
            rtSum += (long) e.getRt();
        }
        gauge("sentinel_pass_qps", app, resource, pass / n);
        gauge("sentinel_block_qps", app, resource, block / n);
        gauge("sentinel_exception_qps", app, resource, exception / n);
        gauge("sentinel_avg_rt_ms", app, resource, success == 0 ? 0 : rtSum / success);
    }

    private void gauge(String name, String app, String resource, long value) {
        String key = name + "|" + app + "|" + resource;
        holders.computeIfAbsent(key, k -> {
            AtomicLong holder = new AtomicLong(value);
            Gauge.builder(name, holder, AtomicLong::get)
                    .description("Sentinel dashboard metric bridged from in-memory store")
                    .tags("app", app, "resource", resource)
                    .register(meterRegistry);
            return holder;
        }).set(value);
    }

    private static long nvl(Long value) {
        return value == null ? 0L : value;
    }
}
