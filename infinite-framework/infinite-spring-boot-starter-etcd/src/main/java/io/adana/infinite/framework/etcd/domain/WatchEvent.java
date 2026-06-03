package io.adana.infinite.framework.etcd.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author stanley
 * @description etcd watch event representing changes to keys
 * @date 2026-06-03
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WatchEvent {

    /**
     * Event type
     */
    private EventType eventType;

    /**
     * The key that changed
     */
    private String key;

    /**
     * The new value (null for DELETE events)
     */
    private String value;

    /**
     * The previous value (null for PUT events on new keys)
     */
    private String prevValue;

    /**
     * The revision of this change
     */
    private Long revision;

    /**
     * Whether this is a stale event
     */
    private boolean stale;

    /**
     * Event types
     */
    public enum EventType {
        /**
         * Key was created or updated
         */
        PUT,

        /**
         * Key was deleted
         */
        DELETE
    }
}
