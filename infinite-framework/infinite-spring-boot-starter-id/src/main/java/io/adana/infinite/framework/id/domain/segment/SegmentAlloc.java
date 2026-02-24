package io.adana.infinite.framework.id.domain.segment;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * Represents a segment allocation from database
 *
 * @author stanley
 * @version v1.0
 * @description segment allocation domain object
 * @date 2025/04/18 00:11
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SegmentAlloc implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Business key (e.g., "user", "order", "payment")
     */
    private String key;

    /**
     * Maximum allocated ID value
     */
    private Long maxId;

    /**
     * Step size for the segment
     */
    private Integer step;

    /**
     * Last update timestamp
     */
    private Long updateTime;
}
