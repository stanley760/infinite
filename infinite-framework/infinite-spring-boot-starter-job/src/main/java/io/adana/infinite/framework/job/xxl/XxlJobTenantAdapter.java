package io.adana.infinite.framework.job.xxl;

import com.xxl.job.core.context.XxlJobContext;
import com.xxl.job.core.context.XxlJobHelper;
import io.adana.infinite.framework.common.job.TenantJobFrameworkAdapter;
import java.util.Map;
import org.aspectj.lang.ProceedingJoinPoint;

/**
 * XXL-Job 的多租户 Job 适配器
 *
 * <p>每个租户执行结束后，通过 {@code XxlJobHelper.log} 将结果写入调度中心可查看的执行日志； 整体失败时调用 {@code
 * XxlJobHelper.handleFail}，让调度中心展示失败并触发告警与失败重试。
 *
 * <p>注意：失败重试是作业粒度的，会全量重跑所有租户（包括已成功的），要求业务保证幂等。 XXL-Job 自身的分片（{@code
 * getShardIndex()/getShardTotal()}）由业务在 handler 内处理， 租户不做打散、全量串行执行。
 *
 * @author stanley
 */
public class XxlJobTenantAdapter implements TenantJobFrameworkAdapter {

    @Override
    public boolean matches(ProceedingJoinPoint joinPoint) {
        // XxlJobContext 是 ThreadLocal，仅当运行在 XXL-Job 执行线程中时才生效
        return XxlJobContext.getXxlJobContext() != null;
    }

    @Override
    public void onTenantFinish(Long tenantId, Object result, Throwable error) {
        if (error != null) {
            XxlJobHelper.log("租户({}) 执行失败: {}", tenantId, error.getMessage());
        } else {
            XxlJobHelper.log("租户({}) 执行成功, 结果: {}", tenantId, result == null ? "" : result);
        }
    }

    @Override
    public void onAllFinish(Map<Long, String> results, boolean success) {
        if (success) {
            return;
        }
        // 标记本次调度失败：调度中心展示失败、触发告警与失败重试
        XxlJobHelper.handleFail("部分租户执行失败: " + results);
    }
}
