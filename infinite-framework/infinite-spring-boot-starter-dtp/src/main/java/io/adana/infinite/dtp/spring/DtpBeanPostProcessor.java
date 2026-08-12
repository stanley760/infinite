package io.adana.infinite.dtp.spring;

import io.adana.infinite.dtp.executor.DtpExecutor;
import io.adana.infinite.dtp.registry.DtpRegistry;
import io.adana.infinite.dtp.support.ExecutorWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * 线程池 Bean 后置处理器。
 * <p>
 * 扫描容器中所有 {@link DtpExecutor} / {@link ThreadPoolExecutor} 类型的 Bean，
 * 自动注册到 {@link DtpRegistry}，使其可被动态刷新、监控、告警。
 * </p>
 * <p>
 * 用法：在用户 @Bean 方法上标注 {@link io.adana.infinite.dtp.annotation.DynamicTp}，
 * 或直接将 DtpExecutor 注册为 Bean 即可被纳管。
 * </p>
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Slf4j
public class DtpBeanPostProcessor implements BeanPostProcessor {

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        if (bean instanceof DtpExecutor) {
            DtpExecutor executor = (DtpExecutor) bean;
            // 若未显式指定名称，则用 beanName 作为线程池名
            if (executor.getThreadPoolName() == null || executor.getThreadPoolName().isEmpty()) {
                executor.setThreadPoolName(beanName);
            }
            ExecutorWrapper wrapper = new ExecutorWrapper(executor);
            DtpRegistry.registerExecutor(wrapper, "beanPostProcessor");
        } else if (bean instanceof ThreadPoolExecutor) {
            // 纳管用户自定义的普通 ThreadPoolExecutor（可被刷新 core/max/keepAlive/queue，但不支持 DtpExecutor 独有参数）
            ExecutorWrapper wrapper = new ExecutorWrapper(beanName, (ThreadPoolExecutor) bean);
            DtpRegistry.registerExecutor(wrapper, "beanPostProcessor");
        }
        return bean;
    }
}
