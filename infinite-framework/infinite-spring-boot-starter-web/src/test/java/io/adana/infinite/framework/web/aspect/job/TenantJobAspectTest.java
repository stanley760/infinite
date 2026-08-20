package io.adana.infinite.framework.web.aspect.job;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.adana.infinite.framework.common.context.TenantContextHolder;
import io.adana.infinite.framework.common.job.TenantJobFrameworkAdapter;
import io.adana.infinite.framework.web.annotation.TenantJob;
import io.adana.infinite.framework.web.service.tenant.TenantFrameworkService;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/**
 * {@link TenantJobAspect} 的单元测试
 *
 * @author stanley
 */
public class TenantJobAspectTest {

    private TenantFrameworkService tenantFrameworkService;
    private ProceedingJoinPoint joinPoint;
    private TenantJob tenantJob;

    @BeforeEach
    public void setUp() {
        tenantFrameworkService = mock(TenantFrameworkService.class);
        joinPoint = mock(ProceedingJoinPoint.class);
        tenantJob = mock(TenantJob.class);
        TenantContextHolder.clear();
    }

    @AfterEach
    public void tearDown() {
        TenantContextHolder.clear();
    }

    @Test
    public void testNoTenant() throws Throwable {
        when(tenantFrameworkService.getTenantIds()).thenReturn(Collections.emptyList());
        TenantJobFrameworkAdapter adapter = mock(TenantJobFrameworkAdapter.class);
        TenantJobAspect aspect = new TenantJobAspect(tenantFrameworkService, providerOf(adapter));

        Object result = aspect.around(joinPoint, tenantJob);

        Assertions.assertNull(result);
        verify(joinPoint, never()).proceed();
        verify(adapter, never()).onAllFinish(any(), org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    public void testAllSuccess() throws Throwable {
        List<Long> tenantIds = Arrays.asList(1L, 2L, 3L);
        when(tenantFrameworkService.getTenantIds()).thenReturn(tenantIds);
        List<Long> seenTenantIds = new ArrayList<>();
        when(joinPoint.proceed())
                .thenAnswer(
                        invocation -> {
                            seenTenantIds.add(TenantContextHolder.getTenantId());
                            return null;
                        });
        TenantJobFrameworkAdapter adapter = mock(TenantJobFrameworkAdapter.class);
        when(adapter.matches(joinPoint)).thenReturn(true);
        TenantJobAspect aspect = new TenantJobAspect(tenantFrameworkService, providerOf(adapter));

        aspect.around(joinPoint, tenantJob);

        // 每个租户都执行，且执行时租户上下文已切换
        Assertions.assertEquals(tenantIds, seenTenantIds);
        // 每个租户执行完都会回调适配器
        for (Long tenantId : tenantIds) {
            verify(adapter).onTenantFinish(tenantId, null, null);
        }
        @SuppressWarnings("unchecked")
        org.mockito.ArgumentCaptor<Map<Long, String>> captor =
                org.mockito.ArgumentCaptor.forClass(Map.class);
        verify(adapter).onAllFinish(captor.capture(), org.mockito.ArgumentMatchers.eq(true));
        Assertions.assertEquals(3, captor.getValue().size());
    }

    @Test
    public void testTenantFailureNotBreakOthers() throws Throwable {
        List<Long> tenantIds = Arrays.asList(1L, 2L);
        when(tenantFrameworkService.getTenantIds()).thenReturn(tenantIds);
        List<Long> seenTenantIds = new ArrayList<>();
        when(joinPoint.proceed())
                .thenAnswer(
                        invocation -> {
                            Long tenantId = TenantContextHolder.getTenantId();
                            seenTenantIds.add(tenantId);
                            if (tenantId == 1L) {
                                throw new IllegalStateException("boom");
                            }
                            return "ok";
                        });
        TenantJobFrameworkAdapter adapter = mock(TenantJobFrameworkAdapter.class);
        when(adapter.matches(joinPoint)).thenReturn(true);
        TenantJobAspect aspect = new TenantJobAspect(tenantFrameworkService, providerOf(adapter));

        aspect.around(joinPoint, tenantJob);

        // 单个租户失败不中断后续租户
        Assertions.assertEquals(Arrays.asList(1L, 2L), seenTenantIds);
        verify(adapter).onTenantFinish(org.mockito.ArgumentMatchers.eq(1L), any(), any());
        verify(adapter)
                .onTenantFinish(
                        org.mockito.ArgumentMatchers.eq(2L),
                        org.mockito.ArgumentMatchers.eq("ok"),
                        org.mockito.ArgumentMatchers.isNull());
        verify(adapter).onAllFinish(any(), org.mockito.ArgumentMatchers.eq(false));
    }

    @Test
    public void testFilterTenantIdsByAdapter() throws Throwable {
        when(tenantFrameworkService.getTenantIds()).thenReturn(Arrays.asList(1L, 2L, 3L));
        List<Long> seenTenantIds = new ArrayList<>();
        when(joinPoint.proceed())
                .thenAnswer(
                        invocation -> {
                            seenTenantIds.add(TenantContextHolder.getTenantId());
                            return null;
                        });
        TenantJobFrameworkAdapter adapter =
                new TenantJobFrameworkAdapter() {
                    @Override
                    public boolean matches(ProceedingJoinPoint joinPoint) {
                        return true;
                    }

                    @Override
                    public List<Long> filterTenantIds(
                            ProceedingJoinPoint joinPoint, List<Long> tenantIds) {
                        // 模拟 ElasticJob 分片：只保留偶数租户
                        return tenantIds.stream().filter(tenantId -> tenantId % 2 == 0).toList();
                    }
                };
        TenantJobAspect aspect = new TenantJobAspect(tenantFrameworkService, providerOf(adapter));

        aspect.around(joinPoint, tenantJob);

        // 只执行了被适配器过滤后的租户
        Assertions.assertEquals(Collections.singletonList(2L), seenTenantIds);
    }

    @Test
    public void testRestoreTenantContext() throws Throwable {
        TenantContextHolder.setTenantId(100L);
        when(tenantFrameworkService.getTenantIds()).thenReturn(Collections.singletonList(1L));
        when(joinPoint.proceed()).thenAnswer(invocation -> null);
        TenantJobAspect aspect = new TenantJobAspect(tenantFrameworkService, providerOf(null));

        aspect.around(joinPoint, tenantJob);

        // 执行完成后恢复原租户上下文
        Assertions.assertEquals(100L, TenantContextHolder.getTenantId());
    }

    private ObjectProvider<TenantJobFrameworkAdapter> providerOf(
            TenantJobFrameworkAdapter adapter) {
        ObjectProvider<TenantJobFrameworkAdapter> provider = mock(ObjectProvider.class);
        when(provider.orderedStream())
                .thenReturn(
                        adapter == null
                                ? java.util.stream.Stream.empty()
                                : java.util.stream.Stream.of(adapter));
        return provider;
    }
}
