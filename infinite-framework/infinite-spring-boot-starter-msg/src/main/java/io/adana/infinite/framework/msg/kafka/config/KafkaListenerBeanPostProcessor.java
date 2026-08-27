package io.adana.infinite.framework.msg.kafka.config;

import io.adana.infinite.framework.msg.kafka.core.KafkaDestinationResolver;
import java.lang.reflect.Field;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.kafka.config.MethodKafkaListenerEndpoint;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.util.ReflectionUtils;
import org.springframework.util.StringUtils;

/**
 * Kafka 消费者监听器后置处理器
 *
 * <p>当启用环境隔离时，自动为 @KafkaListener 注解的 topics 和 groupId 添加环境后缀
 *
 * @author stanley
 */
@Slf4j
public class KafkaListenerBeanPostProcessor implements BeanPostProcessor {

    /**
     * 懒解析：BeanPostProcessor 在容器早期（其余 BeanPostProcessor 尚未注册完）创建， 若直接依赖 KafkaDestinationResolver
     * 会迫使其与 KafkaConfiguration、KafkaEnhanceProperties 等被提前实例化， 触发 "not eligible for getting
     * processed by all BeanPostProcessors" 警告。 ObjectProvider 延迟到真正处理 listener
     * 容器时才解析，彼时容器已进入正常的单例初始化阶段。
     */
    private final ObjectProvider<KafkaDestinationResolver> destinationResolverProvider;

    public KafkaListenerBeanPostProcessor(
            ObjectProvider<KafkaDestinationResolver> destinationResolverProvider) {
        this.destinationResolverProvider = destinationResolverProvider;
    }

    private KafkaDestinationResolver destinationResolver() {
        return destinationResolverProvider.getObject();
    }

    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName)
            throws BeansException {
        // 不需要在初始化前处理
        return bean;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName)
            throws BeansException {
        // 拦截 MessageListenerContainer 的创建，动态修改配置
        if (bean instanceof MessageListenerContainer container) {
            try {
                modifyListenerContainer(container, beanName);
            } catch (Exception e) {
                log.warn("Failed to modify Kafka listener container: {}", beanName, e);
            }
        }

        return bean;
    }

    /**
     * 修改监听器容器的配置
     *
     * <p>注意：Spring Kafka 的内部结构可能因版本而异 此实现尝试通过反射修改 endpoint 的配置
     */
    private void modifyListenerContainer(MessageListenerContainer container, String beanName) {
        try {
            // 尝试获取 endpoint 字段（不同版本的 Spring Kafka 可能有不同的字段名）
            Field endpointField = findEndpointField(container.getClass());

            if (endpointField == null) {
                log.debug("Could not find endpoint field in container: {}", beanName);
                return;
            }

            endpointField.setAccessible(true);
            Object endpoint = endpointField.get(container);

            if (!(endpoint instanceof MethodKafkaListenerEndpoint<?, ?> methodEndpoint)) {
                log.debug(
                        "Endpoint is not MethodKafkaListenerEndpoint for container: {}", beanName);
                return;
            }

            // 修改 topics
            modifyTopics(methodEndpoint, beanName);

            // 修改 groupId
            modifyGroupId(methodEndpoint, beanName);

        } catch (Exception e) {
            log.warn(
                    "Failed to modify listener container properties for bean: {}. "
                            + "This may be due to Spring Kafka version differences.",
                    beanName,
                    e);
        }
    }

    /** 查找 endpoint 字段 */
    private Field findEndpointField(Class<?> clazz) {
        // 尝试常见的字段名
        String[] possibleFieldNames = {"endpoint", "listenerEndpoint"};

        for (String fieldName : possibleFieldNames) {
            Field field = ReflectionUtils.findField(clazz, fieldName);
            if (field != null) {
                return field;
            }
        }

        // 如果没找到，遍历所有字段
        Field[] fields = clazz.getDeclaredFields();
        for (Field field : fields) {
            if (MethodKafkaListenerEndpoint.class.isAssignableFrom(field.getType())) {
                return field;
            }
        }

        return null;
    }

    /** 修改 topics */
    @SuppressWarnings("unchecked")
    private void modifyTopics(MethodKafkaListenerEndpoint<?, ?> endpoint, String beanName) {
        try {
            Field topicsField =
                    ReflectionUtils.findField(
                            MethodKafkaListenerEndpoint.class, "topics", Set.class);

            if (topicsField == null) {
                log.debug("Could not find topics field in MethodKafkaListenerEndpoint");
                return;
            }

            topicsField.setAccessible(true);
            Set<String> topics = (Set<String>) topicsField.get(endpoint);

            if (topics == null || topics.isEmpty()) {
                return;
            }

            Set<String> resolvedTopics = new java.util.HashSet<>();
            boolean modified = false;

            for (String topic : topics) {
                String resolved = destinationResolver().topic(topic);
                resolvedTopics.add(resolved);
                if (!topic.equals(resolved)) {
                    log.info(
                            "KafkaListener [{}] topic modified: {} -> {}",
                            beanName,
                            topic,
                            resolved);
                    modified = true;
                }
            }

            if (modified) {
                topicsField.set(endpoint, resolvedTopics);
            }
        } catch (Exception e) {
            log.warn("Failed to modify topics for bean: {}", beanName, e);
        }
    }

    /** 修改 groupId */
    private void modifyGroupId(MethodKafkaListenerEndpoint<?, ?> endpoint, String beanName) {
        try {
            Field groupIdField =
                    ReflectionUtils.findField(
                            MethodKafkaListenerEndpoint.class, "groupId", String.class);

            if (groupIdField == null) {
                log.debug("Could not find groupId field in MethodKafkaListenerEndpoint");
                return;
            }

            groupIdField.setAccessible(true);
            String groupId = (String) groupIdField.get(endpoint);

            if (!StringUtils.hasText(groupId)) {
                return;
            }

            String resolvedGroupId = destinationResolver().consumerGroup(groupId);

            if (!groupId.equals(resolvedGroupId)) {
                groupIdField.set(endpoint, resolvedGroupId);
                log.info(
                        "KafkaListener [{}] groupId modified: {} -> {}",
                        beanName,
                        groupId,
                        resolvedGroupId);
            }
        } catch (Exception e) {
            log.warn("Failed to modify groupId for bean: {}", beanName, e);
        }
    }
}
