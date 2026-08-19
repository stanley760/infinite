package io.adana.infinite.dtp.adapter;

import io.adana.infinite.dtp.config.DtpExecutorProps;
import io.adana.infinite.dtp.support.ExecutorWrapper;

import java.util.*;
import java.util.concurrent.ThreadPoolExecutor;
import lombok.extern.slf4j.Slf4j;

/**
 * Dubbo Provider 线程池适配器（协议无关）。
 *
 * <p>通过 Dubbo 3.x 官方的 ExecutorRepository
 * 解析业务线程池： dubbo / tri(triple) / rest 等主流协议的 Provider 线程池均注册于该仓库，按 ProviderModel 的 serviceUrl
 * 逐一解析后按实例去重纳管。 切换协议配置（{@code dubbo.protocol.name}）不影响纳管，避免旧版仅支持 DubboProtocol 单协议反射的局限。
 *
 * <p>仅支持 Dubbo 3.x（Spring Cloud Alibaba 2025.x 配套版本）。
 *
 * @author stanley
 * @version 1.1
 * @date 2026-08-19
 */
@Slf4j
public class DubboAdapter implements DtpAdapter {

    private static final String NAME = "dubbo";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public ExecutorWrapper getExecutorWrapper() {
        try {
            List<ThreadPoolExecutor> executors = resolveProtocolExecutors();
            if (executors.isEmpty()) {
                return null;
            }
            // 多个 Provider 服务通常共享同一协议线程池（按端口），取首个纳管即可；
            // 若未来多协议并存产生多个实例，取最大的（主业务线程池）
            ThreadPoolExecutor primary =
                    executors.stream()
                            .max(Comparator.comparingInt(ThreadPoolExecutor::getMaximumPoolSize))
                            .orElseThrow();
            ExecutorWrapper wrapper = new ExecutorWrapper(NAME, primary);
            wrapper.setThreadPoolAliasName("Dubbo " + resolveProtocolName() + " Executor");
            log.info(
                    "DubboAdapter resolved {} executor(s), primary: {} (core={}, max={})",
                    executors.size(),
                    primary.getClass().getSimpleName(),
                    primary.getCorePoolSize(),
                    primary.getMaximumPoolSize());
            return wrapper;
        } catch (Throwable e) {
            // Dubbo 未引入或服务未暴露时静默跳过
            log.debug(
                    "DubboAdapter resolve executor failed (dubbo not present or no provider?)", e);
            return null;
        }
    }

    /**
     * 协议无关解析：遍历所有 ProviderModel，经 ExecutorRepository 解析业务线程池，按实例去重。
     *
     * <p>API 依据（dubbo 3.3.0）：{@code ApplicationModel.getExecutorRepository()} 与 {@code
     * ExecutorRepository.getExecutor(URL)}。 全程字符串反射（dtp 不依赖 dubbo，ClassNotFound 时静默降级）。
     */
    private List<ThreadPoolExecutor> resolveProtocolExecutors() throws Exception {
        Class<?> applicationModelClass =
                Class.forName("org.apache.dubbo.rpc.model.ApplicationModel");
        Class<?> urlClass = Class.forName("org.apache.dubbo.common.URL");

        // ServiceRepository.allProviderModels() → 每个 ProviderModel.getServiceUrl()
        Object serviceRepository =
                applicationModelClass.getMethod("getServiceRepository").invoke(null);
        Object providerModels =
                serviceRepository
                        .getClass()
                        .getMethod("allProviderModels")
                        .invoke(serviceRepository);

        Object executorRepository =
                applicationModelClass.getMethod("getExecutorRepository").invoke(null);

        Map<ThreadPoolExecutor, Boolean> distinct = new IdentityHashMap<>();
        for (Object providerModel : (Iterable<?>) providerModels) {
            // ProviderModel.getServiceUrls() → List<URL>（dubbo 3.3 API，注意是复数）
            Object serviceUrls =
                    providerModel.getClass().getMethod("getServiceUrls").invoke(providerModel);
            if (!(serviceUrls instanceof List<?> urlList)) {
                continue;
            }
            for (Object serviceUrl : urlList) {
                Object executor =
                        executorRepository
                                .getClass()
                                .getMethod("getExecutor", urlClass)
                                .invoke(executorRepository, serviceUrl);
                if (executor instanceof ThreadPoolExecutor threadPoolExecutor) {
                    distinct.putIfAbsent(threadPoolExecutor, Boolean.TRUE);
                }
            }
        }
        return new ArrayList<>(distinct.keySet());
    }

    /** 从 ProviderModel 的 serviceUrl 读取协议名（仅用于别名展示） */
    private String resolveProtocolName() {
        try {
            Class<?> applicationModelClass =
                    Class.forName("org.apache.dubbo.rpc.model.ApplicationModel");
            Object serviceRepository =
                    applicationModelClass.getMethod("getServiceRepository").invoke(null);
            Object providerModels =
                    serviceRepository
                            .getClass()
                            .getMethod("allProviderModels")
                            .invoke(serviceRepository);
            for (Object providerModel : (Iterable<?>) providerModels) {
                Object serviceUrls =
                        providerModel.getClass().getMethod("getServiceUrls").invoke(providerModel);
                if (serviceUrls instanceof List<?> urlList && !urlList.isEmpty()) {
                    Object url = urlList.get(0);
                    return (String) url.getClass().getMethod("getProtocol").invoke(url);
                }
            }
        } catch (Throwable ignore) {
            // 展示信息，失败不影响纳管
        }
        return "provider";
    }

    @Override
    public void refresh(DtpExecutorProps props) {
        // Dubbo 线程池是标准 ThreadPoolExecutor，由 DtpRegistry.refresh 统一处理
        // 适配器无需额外实现，刷新通过注册中心的通用 refresh 逻辑完成
        log.debug(
                "DubboAdapter refresh delegated to DtpRegistry, props: {}",
                props.getThreadPoolName());
    }
}
