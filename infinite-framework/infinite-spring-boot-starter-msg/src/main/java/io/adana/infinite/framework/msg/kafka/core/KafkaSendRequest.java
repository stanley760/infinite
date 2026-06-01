package io.adana.infinite.framework.msg.kafka.core;

import lombok.Builder;
import lombok.Getter;
import org.springframework.kafka.support.SendResult;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Kafka 发送请求对象
 * <p>
 * 封装 Kafka 发送所需的所有参数,支持多种发送模式和高级特性
 * </p>
 *
 * @author stanley
 */
@Getter
@Builder
public class KafkaSendRequest {

    /**
     * 发送模式,默认为 SYNC
     */
    @Builder.Default
    private KafkaSendMode mode = KafkaSendMode.SYNC;

    /**
     * Topic 名称(支持 SpEL 表达式)
     */
    private String topic;

    /**
     * 消息 key,用于分区路由和幂等性保证
     * Kafka 使用 key 进行 partition 路由,相同 key 的消息进入同一 partition
     */
    private String key;

    /**
     * 指定 partition,如果不指定则根据 key 或轮询策略选择
     */
    private Integer partition;

    /**
     * 消息时间戳,如果不指定则使用当前时间
     */
    private Long timestamp;

    /**
     * 单个消息体(非批量模式使用)
     */
    private Object payload;

    /**
     * 批量消息体列表(BATCH 模式使用)
     */
    private List<?> payloads;

    /**
     * 自定义 headers,会自动添加到 ProducerRecord 中
     * 框架会自动添加 traceId 等系统 header
     */
    @Builder.Default
    private Map<String, String> headers = Map.of();

    /**
     * 发送超时时间,默认 3 秒
     * 仅对 SYNC 模式有效
     */
    @Builder.Default
    private Duration timeout = Duration.ofSeconds(3);

    /**
     * 异步回调函数,用于 ASYNC 模式
     * 参数: SendResult(成功时), Throwable(失败时)
     */
    private BiConsumer<SendResult<String, Object>, Throwable> callback;
    
    /**
     * 事务 ID,用于 TRANSACTIONAL 模式
     * 如果不指定,使用 KafkaTemplate 配置的事务 ID
     */
    private String transactionalId;
}
