package io.adana.infinite.dtp.adapter;

import io.adana.infinite.dtp.config.DtpExecutorProps;
import io.adana.infinite.dtp.support.ExecutorWrapper;
import java.lang.reflect.Method;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEvent;
import org.springframework.context.event.EventListener;

/**
 * Tomcat 内部线程池适配器。
 *
 * <p>Tomcat 使用 {@code org.apache.catalina.core.StandardThreadExecutor}（非标准 ThreadPoolExecutor），
 * 通过反射获取其 maxThreads / minSpareThreads 属性，在配置变更时调用 {@code setMaxThreads} / {@code
 * setMinSpareThreads} 实时刷新。
 *
 * <p>通过反射监听 {@code WebServerInitializedEvent}（避免编译期依赖 spring-boot-web-server 模块）， 事件触发时从 webServer
 * 反射拿到 Tomcat 内部线程池。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Slf4j
public class TomcatAdapter implements DtpAdapter {

    private static final String TOMCAT_THREAD_EXECUTOR =
            "org.apache.catalina.core.StandardThreadExecutor";
    private static final String WEB_SERVER_EVENT =
            "org.springframework.boot.web.context.WebServerInitializedEvent";
    private static final String NAME = "tomcat";

    private volatile Object tomcatExecutor;
    private volatile DtpExecutorProps props;

    /**
     * 监听 WebServer 初始化事件（反射方式，避免编译期依赖 web 模块）。
     *
     * @param event Spring 应用事件
     */
    @EventListener
    public void onApplicationEvent(ApplicationEvent event) {
        if (!event.getClass().getName().equals(WEB_SERVER_EVENT)) {
            return;
        }
        try {
            Method getWebServer = event.getClass().getMethod("getWebServer");
            Object webServer = getWebServer.invoke(event);
            Object executor = resolveTomcatExecutor(webServer);
            if (executor != null) {
                this.tomcatExecutor = executor;
                log.info("TomcatAdapter resolved executor: {}", executor.getClass().getName());
                // 事件到达后若已有配置，立即刷新一次
                if (props != null) {
                    refresh(props);
                }
            }
        } catch (Exception e) {
            log.debug("TomcatAdapter resolve executor failed (tomcat not present?)", e);
        }
    }

    /**
     * 从 WebServer 反射拿到 Tomcat 内部线程池。
     *
     * <p>路径: TomcatWebServer -> Tomcat -> Server -> Service[] -> Connector[] -> ProtocolHandler ->
     * executor
     */
    private Object resolveTomcatExecutor(Object webServer) throws Exception {
        if (webServer == null) {
            return null;
        }
        Method getTomcat = findMethod(webServer.getClass(), "getTomcat");
        if (getTomcat == null) {
            return null;
        }
        Object tomcat = getTomcat.invoke(webServer);
        Method findServer = tomcat.getClass().getMethod("getServer");
        Object server = findServer.invoke(tomcat);
        Method findServices = server.getClass().getMethod("findServices");
        Object[] services = (Object[]) findServices.invoke(server);
        if (services == null || services.length == 0) {
            return null;
        }
        for (Object service : services) {
            Method findConnectors = service.getClass().getMethod("findConnectors");
            Object[] connectors = (Object[]) findConnectors.invoke(service);
            if (connectors == null) {
                continue;
            }
            for (Object connector : connectors) {
                Method getProtocol = connector.getClass().getMethod("getProtocolHandler");
                Object protocolHandler = getProtocol.invoke(connector);
                Method getExecutor = protocolHandler.getClass().getMethod("getExecutor");
                Object executor = getExecutor.invoke(protocolHandler);
                if (executor != null
                        && executor.getClass().getName().equals(TOMCAT_THREAD_EXECUTOR)) {
                    return executor;
                }
            }
        }
        return null;
    }

    private Method findMethod(Class<?> clazz, String name) {
        for (Method m : clazz.getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == 0) {
                return m;
            }
        }
        return null;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public ExecutorWrapper getExecutorWrapper() {
        // StandardThreadExecutor 不继承 ThreadPoolExecutor，无法放入 ExecutorWrapper.executor，
        // 当前简化版仅支持参数刷新，不纳入统一监控采集（Tomcat 自带 Management API 可查指标）
        return null;
    }

    /**
     * 刷新 Tomcat 线程池参数：反射调用 setMaxThreads / setMinSpareThreads。
     *
     * @param props 最新配置
     */
    @Override
    public void refresh(DtpExecutorProps props) {
        if (tomcatExecutor == null || props == null) {
            return;
        }
        try {
            if (props.getMaximumPoolSize() > 0) {
                Method setMax = tomcatExecutor.getClass().getMethod("setMaxThreads", int.class);
                setMax.invoke(tomcatExecutor, props.getMaximumPoolSize());
            }
            if (props.getCorePoolSize() > 0) {
                Method setMin =
                        tomcatExecutor.getClass().getMethod("setMinSpareThreads", int.class);
                setMin.invoke(tomcatExecutor, props.getCorePoolSize());
            }
            log.info(
                    "TomcatAdapter refresh done, maxThreads: {}, minSpareThreads: {}",
                    props.getMaximumPoolSize(),
                    props.getCorePoolSize());
        } catch (Exception e) {
            log.error("TomcatAdapter refresh failed", e);
        }
    }

    /**
     * 设置刷新用的配置参数（由 DtpAdapterRegistrar 在配置加载后调用）。
     *
     * @param props 配置
     */
    public void setProps(DtpExecutorProps props) {
        this.props = props;
    }
}
