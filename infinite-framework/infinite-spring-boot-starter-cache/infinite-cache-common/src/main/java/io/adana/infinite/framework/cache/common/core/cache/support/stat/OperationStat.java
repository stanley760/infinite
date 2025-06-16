package io.adana.infinite.framework.cache.common.core.cache.support.stat;

import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author stanley
 * @description:
 * @datetime 2025-06-16 9:46
 * @version: 1.0
 */
@Getter
public class OperationStat implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private long count;
    private long timeSum;
    private long minTime = Long.MAX_VALUE;
    private long maxTime = 0;

    public void updateTime(long time) {
        this.count++;
        this.timeSum += time;
        this.minTime = Math.min(this.minTime, time);
        this.maxTime = Math.max(this.maxTime, time);
    }

    public void updateTime(long time, int batchSize) {
        this.count += batchSize;
        this.timeSum += time;
        this.minTime = Math.min(this.minTime, time);
        this.maxTime = Math.max(this.maxTime, time);
    }

    public double avgTime() {
        return count == 0 ? 0 : (double) timeSum / count;
    }

    public long getMinTime() {
        return minTime == Long.MAX_VALUE ? 0 : minTime;
    }

}
