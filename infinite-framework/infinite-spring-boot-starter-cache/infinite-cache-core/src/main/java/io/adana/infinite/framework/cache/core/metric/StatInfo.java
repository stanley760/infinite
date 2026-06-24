package io.adana.infinite.framework.cache.core.metric;

import io.adana.infinite.framework.cache.core.support.stat.CacheStat;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * @author stanley
 * @version v1.0
 * @description state information
 * @date 2025/06/14 14:15
 */
@Setter
@Getter
public class StatInfo {

    private List<CacheStat> stats;

    private long startTime;

    private long endTime;
}
