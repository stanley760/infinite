package io.adana.infinite.framework.cache.core.support.message;

import java.io.Serial;
import java.io.Serializable;
import lombok.Getter;
import lombok.Setter;

/**
 * 缓存广播消息。
 *
 * <p>type 1-4 为本地缓存失效通知；{@link #TYPE_CONFIG_REFRESH} 为配置覆盖全量同步（P2）， payload 为覆盖清单 JSON。
 *
 * <p>必须 Serializable：默认 java 值编码器经 ObjectOutputStream 序列化本消息。
 *
 * @author stanley
 * @description:
 * @date 2025-05-28 14:10
 */
@Getter
@Setter
public class CacheMessage implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    public static final int TYPE_PUT = 1;
    public static final int TYPE_PUT_ALL = 2;
    public static final int TYPE_REMOVE = 3;
    public static final int TYPE_REMOVE_ALL = 4;

    /** 配置覆盖全量同步：接收方按 configPayload 应用覆盖，不做失效 */
    public static final int TYPE_CONFIG_REFRESH = 5;

    /** 治理策略全量同步（P3）：接收方按 policyPayload 应用审批策略，不做失效 */
    public static final int TYPE_POLICY_REFRESH = 6;

    private String sourceId;

    private String group;

    private String cacheName;

    private int type;

    private Object[] keys;

    /** this field is reserved. */
    private Object[] values;

    /** TYPE_CONFIG_REFRESH 的 payload：覆盖清单 JSON（其余类型为 null） */
    private String configPayload;

    /** TYPE_POLICY_REFRESH 的 payload：治理策略全量 JSON（其余类型为 null） */
    private String policyPayload;
}
