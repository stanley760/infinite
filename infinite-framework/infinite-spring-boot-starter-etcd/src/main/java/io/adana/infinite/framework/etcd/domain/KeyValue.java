package io.adana.infinite.framework.etcd.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author sakura
 * @description etcd key-value pair wrapper
 * @date 2024-02-11
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KeyValue implements Serializable {

    @Serial
    private static final long serialVersionUID = -123456789012345678L;

    /**
     * The key
     */
    private String key;

    /**
     * The value
     */
    private String value;

    /**
     * The revision of the key-value
     */
    private Long revision;

    /**
     * The creation revision
     */
    private Long createRevision;

    /**
     * The modification revision
     */
    private Long modRevision;

    /**
     * The version of the key
     */
    private Long version;

    /**
     * The lease id attached to the key
     */
    private Long lease;
}
