package io.adana.infinite.framework.common.job;

import java.util.List;
import java.util.Map;
import org.aspectj.lang.ProceedingJoinPoint;

/**
 * 多租户 Job 框架适配器 SPI
 *
 * <p>由具体 Job 框架的 starter 提供实现（如 xxl-job、elasticjob），供 {@code TenantJobAspect} 在按租户逐个执行 Job 时回调，用于：
 *
 * <ul>
 *   <li>租户过滤：如 ElasticJob 按 {@code ShardingContext} 分片打散租户，避免分片实例重复执行
 *   <li>结果上报：如 XXL-Job 通过 {@code XxlJobHelper.log} 将每个租户的结果写入调度中心执行日志
 *   <li>失败上报：如 XXL-Job 调用 {@code XxlJobHelper.handleFail}、ElasticJob 抛出异常触发 tracing/failover
 * </ul>
 *
 * <p>实现必须是无状态的（单例、可能被并发执行的任务共享）。
 *
 * @author stanley
 */
public interface TenantJobFrameworkAdapter {

    /**
     * 当前调用是否运行在该 Job 框架的上下文中
     *
     * <p>例如 XXL-Job 实现可检查 {@code XxlJobContext} ThreadLocal 是否存在， ElasticJob 实现可检查方法参数中是否携带 {@code
     * ShardingContext}。
     *
     * @param joinPoint 切点
     * @return 是否匹配
     */
    boolean matches(ProceedingJoinPoint joinPoint);

    /**
     * 执行前对租户列表做过滤
     *
     * <p>默认不过滤。ElasticJob 实现在分片总数大于 1 时，只保留命中当前分片的租户。
     *
     * @param joinPoint 切点
     * @param tenantIds 租户编号列表
     * @return 过滤后的租户编号列表
     */
    default List<Long> filterTenantIds(ProceedingJoinPoint joinPoint, List<Long> tenantIds) {
        return tenantIds;
    }

    /**
     * 单个租户执行结束后的回调
     *
     * <p>result 与 error 二选一：执行成功时 error 为 null，执行失败时 result 为 null。
     *
     * @param tenantId 租户编号
     * @param result 执行结果，可能为 null
     * @param error 执行异常，成功时为 null
     */
    default void onTenantFinish(Long tenantId, Object result, Throwable error) {}

    /**
     * 所有租户执行结束后的回调
     *
     * <p>整体失败时可抛出异常向上传播（如 ElasticJob 依赖异常触发失效转移）， 也可选择不抛出、由实现内部向框架上报失败（如 XXL-Job 调用 handleFail）。
     *
     * <p>注意：Job 框架的重试是作业粒度的，重试会全量重跑所有租户（包括已成功的）， 要求业务保证幂等。
     *
     * @param results 各租户执行结果：key 为租户编号，value 为结果描述或异常信息
     * @param success 是否全部成功
     * @throws Throwable 需要向 Job 框架传播的失败
     */
    default void onAllFinish(Map<Long, String> results, boolean success) throws Throwable {}
}
