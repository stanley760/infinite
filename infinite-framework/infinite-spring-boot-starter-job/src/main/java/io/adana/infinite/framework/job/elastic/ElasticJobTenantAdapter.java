package io.adana.infinite.framework.job.elastic;

import io.adana.infinite.framework.common.job.TenantJobFrameworkAdapter;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.apache.shardingsphere.elasticjob.api.ShardingContext;
import org.aspectj.lang.ProceedingJoinPoint;

/**
 * ElasticJob 的多租户 Job 适配器
 *
 * <p>分片总数大于 1 时，将租户按分片打散（{@code tenantId % 分片总数 == 当前分片序号}）， 每个分片实例只执行命中的租户，避免分片导致的重复执行；分片总数为 1
 * 时全量执行。
 *
 * <p>整体失败时抛出异常，由 ElasticJob 的错误处理与事件追踪记录失败， 开启了 failover 的作业可触发失效转移。注意失效转移与 misfire 重跑同样是作业粒度，
 * 会全量重跑该分片的所有租户（包括已成功的），要求业务保证幂等。
 *
 * @author stanley
 */
public class ElasticJobTenantAdapter implements TenantJobFrameworkAdapter {

    @Override
    public boolean matches(ProceedingJoinPoint joinPoint) {
        // SimpleJob.execute(ShardingContext) 的方法参数中携带分片上下文
        return getShardingContext(joinPoint) != null;
    }

    @Override
    public List<Long> filterTenantIds(ProceedingJoinPoint joinPoint, List<Long> tenantIds) {
        ShardingContext context = getShardingContext(joinPoint);
        if (context == null || context.getShardingTotalCount() <= 1) {
            return tenantIds;
        }
        // 按分片打散租户，避免每个分片实例都执行全量租户
        return tenantIds.stream()
                .filter(
                        tenantId ->
                                Math.floorMod(tenantId, context.getShardingTotalCount())
                                        == context.getShardingItem())
                .toList();
    }

    @Override
    public void onAllFinish(Map<Long, String> results, boolean success) throws Throwable {
        if (success) {
            return;
        }
        // 抛出异常让 ElasticJob 记录本次执行失败（tracing），开启 failover 的作业可触发失效转移
        throw new IllegalStateException("部分租户执行失败: " + results);
    }

    private ShardingContext getShardingContext(ProceedingJoinPoint joinPoint) {
        return Arrays.stream(joinPoint.getArgs())
                .filter(ShardingContext.class::isInstance)
                .map(ShardingContext.class::cast)
                .findFirst()
                .orElse(null);
    }
}
