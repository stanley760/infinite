package io.adana.infinite.dtp.adapter;

import io.adana.infinite.dtp.config.DtpExecutorProps;
import io.adana.infinite.dtp.support.ExecutorWrapper;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * RocketMQ 消费端线程池适配器。
 * <p>
 * RocketMQ 客户端 {@code DefaultMQPushConsumer} 内部维护一个 consumeExecutor
 * （ThreadPoolExecutor），通过反射从消费者实例获取并纳管。
 * </p>
 * <p>
 * 由于消费者实例由用户代码创建，本适配器通过 Spring 容器扫描
 * {@code DefaultMQPushConsumer} Bean 获取。
 * </p>
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Slf4j
public class RocketMqAdapter implements DtpAdapter {

    private static final String NAME = "rocketMq";

    private volatile ThreadPoolExecutor consumeExecutor;

    /**
     * 注入消费者实例（由 DtpAdapterRegistrar 从容器中查找后调用）。
     *
     * @param consumer RocketMQ 消费者实例
     */
    public void bindConsumer(Object consumer) {
        if (consumer == null) {
            return;
        }
        try {
            ThreadPoolExecutor executor = resolveConsumeExecutor(consumer);
            if (executor != null) {
                this.consumeExecutor = executor;
                log.info("RocketMqAdapter bound consumer: {}", consumer.getClass().getName());
            }
        } catch (Exception e) {
            log.debug("RocketMqAdapter bind consumer failed", e);
        }
    }

    /**
     * 反射获取消费者内部线程池。
     * <p>
     * 路径: DefaultMQPushConsumer.defaultMQPushConsumerImpl.consumeMessageService.consumeExecutor
     * </p>
     */
    @SuppressWarnings("unchecked")
    private ThreadPoolExecutor resolveConsumeExecutor(Object consumer) throws Exception {
        // 尝试获取 defaultMQPushConsumerImpl
        Method getImpl = findMethod(consumer.getClass(), "getDefaultMQPushConsumerImpl");
        if (getImpl == null) {
            return null;
        }
        Object impl = getImpl.invoke(consumer);
        if (impl == null) {
            return null;
        }
        // 获取 consumeMessageService
        Field serviceField = findField(impl.getClass(), "consumeMessageService");
        if (serviceField == null) {
            return null;
        }
        serviceField.setAccessible(true);
        Object service = serviceField.get(impl);
        if (service == null) {
            return null;
        }
        // 获取 consumeExecutor
        Field executorField = findField(service.getClass(), "consumeExecutor");
        if (executorField == null) {
            return null;
        }
        executorField.setAccessible(true);
        Object executor = executorField.get(service);
        return executor instanceof ThreadPoolExecutor ? (ThreadPoolExecutor) executor : null;
    }

    private Method findMethod(Class<?> clazz, String name) {
        for (Method m : clazz.getDeclaredMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == 0) {
                m.setAccessible(true);
                return m;
            }
        }
        Class<?> superClass = clazz.getSuperclass();
        return superClass != null ? findMethod(superClass, name) : null;
    }

    private Field findField(Class<?> clazz, String name) {
        for (Field f : clazz.getDeclaredFields()) {
            if (f.getName().equals(name)) {
                return f;
            }
        }
        Class<?> superClass = clazz.getSuperclass();
        return superClass != null ? findField(superClass, name) : null;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public ExecutorWrapper getExecutorWrapper() {
        if (consumeExecutor == null) {
            return null;
        }
        ExecutorWrapper wrapper = new ExecutorWrapper(NAME, consumeExecutor);
        wrapper.setThreadPoolAliasName("RocketMQ Consume Executor");
        return wrapper;
    }

    @Override
    public void refresh(DtpExecutorProps props) {
        // RocketMQ 消费线程池是标准 ThreadPoolExecutor，由 DtpRegistry.refresh 统一处理
        log.debug("RocketMqAdapter refresh delegated to DtpRegistry, props: {}", props.getThreadPoolName());
    }
}
