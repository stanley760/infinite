package io.adana.infinite.framework.cache.core.support.stat;

import io.adana.infinite.framework.cache.core.exception.CacheException;
import java.io.Serial;
import java.io.Serializable;
import lombok.Getter;
import lombok.Setter;

/**
 * @author stanley
 * @date 2025-06-16 9:39
 * @version 1.0
 */
@Getter
public class CacheStat implements Serializable, Cloneable {

    @Serial private static final long serialVersionUID = -8802969946750554026L;

    // 必要的getter/setter方法
    // 基本信息
    @Setter protected String group;
    @Setter protected String cacheName;
    @Setter protected long statStartTime;
    @Setter protected long statEndTime;

    // 操作统计访问器
    // Get操作统计
    private final OperationStat getStat = new OperationStat();
    // Get操作相关
    private long getHitCount;
    private long getMissCount;
    private long getFailCount;
    private long getExpireCount;

    // Put操作统计
    private final OperationStat putStat = new OperationStat();
    // Put操作相关
    private long putSuccessCount;
    private long putFailCount;

    // Remove操作统计
    private final OperationStat removeStat = new OperationStat();
    // Remove操作相关
    private long removeSuccessCount;
    private long removeFailCount;

    // Load操作统计
    private final OperationStat loadStat = new OperationStat();
    // Load操作相关
    private long loadSuccessCount;
    private long loadFailCount;

    @Override
    public CacheStat clone() {
        try {
            return (CacheStat) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new CacheException(e);
        }
    }

    // 计算TPS的通用方法
    private double calculateTps(long count) {
        long endTime = this.statEndTime == 0 ? System.currentTimeMillis() : this.statEndTime;
        long duration = endTime - statStartTime;
        return duration == 0 ? 0 : 1000.0 * count / duration;
    }

    // 统计计算方法
    public double qps() {
        return calculateTps(getStat.getCount());
    }

    public double putTps() {
        return calculateTps(putStat.getCount());
    }

    public double removeTps() {
        return calculateTps(removeStat.getCount());
    }

    public double loadQps() {
        return calculateTps(loadStat.getCount());
    }

    public double hitRate() {
        return getStat.getCount() == 0 ? 0 : (double) getHitCount / getStat.getCount();
    }

    public double avgGetTime() {
        return getStat.avgTime();
    }

    public double avgPutTime() {
        return putStat.avgTime();
    }

    public double avgRemoveTime() {
        return removeStat.avgTime();
    }

    public double avgLoadTime() {
        return loadStat.avgTime();
    }

    // Builder模式
    public static class Builder {
        private final CacheStat stat = new CacheStat();

        public Builder group(String group) {
            stat.group = group;
            return this;
        }

        public Builder cacheName(String cacheName) {
            stat.cacheName = cacheName;
            return this;
        }

        public Builder startTime(long startTime) {
            stat.statStartTime = startTime;
            return this;
        }

        public CacheStat build() {
            return stat;
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public void incrementGetHitCount() {
        this.getHitCount++;
    }

    public void incrementGetMissCount() {
        this.getMissCount++;
    }

    public void incrementGetFailCount() {
        this.getFailCount++;
    }

    public void incrementGetFailCount(int count) {
        this.getFailCount += count;
    }

    public void incrementGetExpireCount() {
        this.getExpireCount++;
    }

    public void incrementPutSuccessCount() {
        this.putSuccessCount++;
    }

    public void incrementPutSuccessCount(int count) {
        this.putSuccessCount += count;
    }

    public void incrementPutFailCount() {
        this.putFailCount++;
    }

    public void incrementPutFailCount(int count) {
        this.putFailCount += count;
    }

    public void incrementRemoveSuccessCount() {
        this.removeSuccessCount++;
    }

    public void incrementRemoveSuccessCount(int count) {
        this.removeSuccessCount += count;
    }

    public void incrementRemoveFailCount() {
        this.removeFailCount++;
    }

    public void incrementRemoveFailCount(int count) {
        this.removeFailCount += count;
    }

    public void incrementLoadSuccessCount() {
        this.loadSuccessCount++;
    }

    public void incrementLoadSuccessCount(int count) {
        this.loadSuccessCount += count;
    }

    public void incrementLoadFailCount() {
        this.loadFailCount++;
    }

    public void incrementLoadFailCount(int count) {
        this.loadFailCount += count;
    }
}
