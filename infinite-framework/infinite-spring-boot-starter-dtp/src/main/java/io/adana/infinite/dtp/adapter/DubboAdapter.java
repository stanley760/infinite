package io.adana.infinite.dtp.adapter;

import io.adana.infinite.dtp.config.DtpExecutorProps;
import io.adana.infinite.dtp.support.ExecutorWrapper;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Method;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * Dubbo 内部线程池适配器。
 * <p>
 * Dubbo 的 Protocol（默认 DubboProtocol）在暴露服务时创建线程池，
 * 通过反射从 {@code ProtocolSPIWrapper} / {@code DubboProtocol} 获取内部 ExecutorService，
 * 若为 ThreadPoolExecutor 则纳管到注册中心统一监控。
 * </p>
 * <p>
 * 仅支持 Dubbo 3.x（Spring Cloud Alibaba 2025.x 配套版本）。
 * </p>
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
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
            ThreadPoolExecutor executor = resolveDubboExecutor();
            if (executor == null) {
                return null;
            }
            ExecutorWrapper wrapper = new ExecutorWrapper(NAME, executor);
            wrapper.setThreadPoolAliasName("Dubbo Internal Executor");
            log.info("DubboAdapter resolved executor: {}", executor.getClass().getName());
            return wrapper;
        } catch (Throwable e) {
            // Dubbo 未引入时 ClassNotFound，静默跳过
            log.debug("DubboAdapter resolve executor failed (dubbo not present?)", e);
            return null;
        }
    }

    /**
     * 反射获取 Dubbo 内部线程池。
     * <p>
     * 路径: DubboProtocol.getDefaultServer().getExecutorService()
     * 不同版本 API 有差异，这里用反射尝试多种路径。
     * </p>
     */
    private ThreadPoolExecutor resolveDubboExecutor() throws Exception {
        Class<?> protocolClass;
        try {
            protocolClass = Class.forName("org.apache.dubbo.rpc.protocol.dubbo.DubboProtocol");
        } catch (ClassNotFoundException e) {
            return null;
        }
        Method getDefault = protocolClass.getMethod("getDubboProtocol");
        Object protocol = getDefault.invoke(null);
        if (protocol == null) {
            return null;
        }
        Method getServer = protocol.getClass().getMethod("getServer");
        Object server = getServer.invoke(protocol);
        if (server == null) {
            return null;
        }
        Method getExecutor = server.getClass().getMethod("getExecutorService");
        Object executor = getExecutor.invoke(server);
        if (executor instanceof ThreadPoolExecutor) {
            return (ThreadPoolExecutor) executor;
        }
        return null;
    }

    @Override
    public void refresh(DtpExecutorProps props) {
        // Dubbo 线程池是标准 ThreadPoolExecutor，由 DtpRegistry.refresh 统一处理
        // 适配器无需额外实现，刷新通过注册中心的通用 refresh 逻辑完成
        log.debug("DubboAdapter refresh delegated to DtpRegistry, props: {}", props.getThreadPoolName());
    }
}
