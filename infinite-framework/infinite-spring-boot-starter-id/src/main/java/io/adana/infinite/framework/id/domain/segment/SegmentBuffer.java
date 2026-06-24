package io.adana.infinite.framework.id.domain.segment;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/04/18 00:09
 */
public class SegmentBuffer {
    /** 双buffer */
    private final Segment[] segments;

    /** 线程是否在运行中 */
    private final AtomicBoolean threadRunning;

    /**
     * Dedicated lock object for segment buffer synchronization. Using a private final object avoids
     * the "synchronization on method parameter" warning and prevents external code from interfering
     * with the lock.
     */
    private final Object lock = new Object();

    private String key;

    /** 当前的使用的segment的index */
    private volatile int currentPos;

    /** 下一个segment是否处于可切换状态 */
    private volatile boolean nextReady;

    /** 是否初始化完成 */
    private volatile boolean initOk;

    private volatile int step;

    private volatile int minStep;

    private volatile long updateTimestamp;

    private volatile double threshold = 0.9;

    public SegmentBuffer() {
        segments = new Segment[] {new Segment(this), new Segment(this)};
        currentPos = 0;
        nextReady = false;
        initOk = false;
        threadRunning = new AtomicBoolean(false);
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public Segment[] getSegments() {
        return segments;
    }

    public Segment getCurrent() {
        return segments[currentPos];
    }

    public int getCurrentPos() {
        return currentPos;
    }

    public int nextPos() {
        return (currentPos + 1) % 2;
    }

    public void switchPos() {
        currentPos = nextPos();
    }

    public boolean isInitOk() {
        return initOk;
    }

    public void setInitOk(boolean initOk) {
        this.initOk = initOk;
    }

    public boolean isNextReady() {
        return nextReady;
    }

    public void setNextReady(boolean nextReady) {
        this.nextReady = nextReady;
    }

    public AtomicBoolean getThreadRunning() {
        return threadRunning;
    }

    /**
     * Get the dedicated lock object for synchronizing segment buffer operations. Use this instead
     * of synchronizing on the SegmentBuffer instance itself.
     *
     * @return lock object
     */
    public Object getLock() {
        return lock;
    }

    public int getStep() {
        return step;
    }

    public void setStep(int step) {
        this.step = step;
    }

    public int getMinStep() {
        return minStep;
    }

    public void setMinStep(int minStep) {
        this.minStep = minStep;
    }

    public long getUpdateTimestamp() {
        return updateTimestamp;
    }

    public void setUpdateTimestamp(long updateTimestamp) {
        this.updateTimestamp = updateTimestamp;
    }

    public double getThreshold() {
        return threshold;
    }

    public void setThreshold(double threshold) {
        this.threshold = threshold;
    }

    /**
     * Check if current segment is running low and needs next buffer
     *
     * @return true if current segment is below configured threshold
     */
    public boolean isNextSegmentRequired() {
        Segment current = getCurrent();
        long idle = current.getIdle();
        double thresholdValue = step * (1 - threshold);
        return idle < thresholdValue && !nextReady;
    }

    /** Switch to next segment buffer */
    public synchronized void switchToNextSegment() {
        if (nextReady) {
            switchPos();
            nextReady = false;
            updateTimestamp = System.currentTimeMillis();
        }
    }

    @Override
    public String toString() {
        return "SegmentBuffer{"
                + "key='"
                + key
                + '\''
                + ", segments="
                + Arrays.toString(segments)
                + ", currentPos="
                + currentPos
                + ", nextReady="
                + nextReady
                + ", initOk="
                + initOk
                + ", threadRunning="
                + threadRunning
                + ", step="
                + step
                + ", minStep="
                + minStep
                + ", updateTimestamp="
                + updateTimestamp
                + '}';
    }
}
