package io.adana.infinite.framework.cache.common.core.metric;

import io.adana.infinite.framework.cache.common.core.cache.support.stat.CacheStat;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * @author stanley
 * @version v1.0
 * @description state information
 * @date 2025/06/14 14:15
 **/
@Setter
@Getter
public class StatInfo {

    private List<CacheStat> stats;

    private long startTime;

    private long endTime;
}
