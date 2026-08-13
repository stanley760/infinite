package io.adana.infinite.dtp.adapter;

import io.adana.infinite.dtp.config.DtpExecutorProps;
import io.adana.infinite.dtp.config.DtpProperties;
import io.adana.infinite.dtp.registry.DtpRegistry;
import io.adana.infinite.dtp.support.ExecutorWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationContext;

import jakarta.annotation.PostConstruct;

import java.util.List;

/**
 * 三方适配器注册器。
 * <p>
 * 容器就绪后，遍历所有 {@link DtpAdapter}：
 * <ol>
 *   <li>调用 {@link DtpAdapter#getExecutorWrapper()} 获取内部线程池</li>
 *   <li>非 null 则注册到 {@link DtpRegistry}，纳入统一监控告警</li>
 *   <li>若配置中指定了对应中间件的参数，立即触发刷新</li>
 * </ol>
 * </p>
 * <p>
 * RocketMQ 消费者实例需从容器中查找后绑定到 {@link RocketMqAdapter}。
 * </p>
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Slf4j
public class DtpAdapterRegistrar {

    private final List<DtpAdapter> adapters;

    private final DtpProperties dtpProperties;

    private final ApplicationContext applicationContext;

    public DtpAdapterRegistrar(List<DtpAdapter> adapters,
                               DtpProperties dtpProperties,
                               ApplicationContext applicationContext) {
        this.adapters = adapters != null ? adapters : List.of();
        this.dtpProperties = dtpProperties;
        this.applicationContext = applicationContext;
    }

    @PostConstruct
    public void register() {
        for (DtpAdapter adapter : adapters) {
            try {
                bindRocketMqConsumer(adapter);
                ExecutorWrapper wrapper = adapter.getExecutorWrapper();
                if (wrapper != null) {
                    DtpRegistry.registerExecutor(wrapper, "adapter:" + adapter.name());
                    log.info("DtpAdapterRegistrar registered [{}] executor to DtpRegistry", adapter.name());
                }
                refreshAdapter(adapter);
            } catch (Exception e) {
                log.error("DtpAdapterRegistrar register [{}] failed", adapter.name(), e);
            }
        }
    }

    /**
     * 若为 RocketMqAdapter，从容器中查找消费者 Bean 绑定。
     */
    private void bindRocketMqConsumer(DtpAdapter adapter) {
        if (!(adapter instanceof RocketMqAdapter)) {
            return;
        }
        RocketMqAdapter rocketMqAdapter = (RocketMqAdapter) adapter;
        try {
            // 尝试获取 DefaultMQPushConsumer Bean（用户项目中定义）
            ObjectProvider<?> consumerProvider = applicationContext
                    .getBeanProvider(Class.forName("org.apache.rocketmq.client.consumer.DefaultMQPushConsumer"));
            Object consumer = consumerProvider.getIfAvailable();
            if (consumer != null) {
                rocketMqAdapter.bindConsumer(consumer);
            }
        } catch (ClassNotFoundException e) {
            // RocketMQ 未引入，跳过
            log.debug("RocketMqAdapter: DefaultMQPushConsumer class not found, skip bind");
        } catch (Exception e) {
            log.warn("RocketMqAdapter bind consumer failed", e);
        }
    }

    /**
     * 若配置中指定了对应中间件的参数，触发刷新。
     */
    private void refreshAdapter(DtpAdapter adapter) {
        DtpExecutorProps props = resolveAdapterProps(adapter);
        if (props != null) {
            adapter.refresh(props);
            if (adapter instanceof TomcatAdapter) {
                ((TomcatAdapter) adapter).setProps(props);
            }
        }
    }

    /**
     * 从全局配置中获取对应适配器的参数。
     */
    private DtpExecutorProps resolveAdapterProps(DtpAdapter adapter) {
        switch (adapter.name()) {
            case "tomcat":
                return dtpProperties.getTomcatTp();
            case "dubbo":
                return dtpProperties.getDubboTp();
            case "rocketMq":
                return dtpProperties.getRocketMqTp();
            default:
                return null;
        }
    }
}
