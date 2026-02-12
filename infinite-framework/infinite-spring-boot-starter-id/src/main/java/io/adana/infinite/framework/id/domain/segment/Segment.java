package io.adana.infinite.framework.id.domain.segment;

import io.adana.infinite.framework.id.exception.SegmentOverflowException;

import java.util.concurrent.atomic.AtomicLong;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/04/18 00:08
 **/
public class Segment {
    private final SegmentBuffer buffer;
    private AtomicLong value = new AtomicLong(0);
    private volatile long max;
    private volatile int step;
    private volatile int randomStep;

    public Segment(SegmentBuffer buffer) {
        this.buffer = buffer;
    }

    public AtomicLong getValue() {
        return value;
    }

    public void setValue(AtomicLong value) {
        this.value = value;
    }

    public long getMax() {
        return max;
    }

    public void setMax(long max) {
        this.max = max;
    }

    public int getStep() {
        return step;
    }

    public void setStep(int step) {
        this.step = step;
    }

    public SegmentBuffer getBuffer() {
        return buffer;
    }

    public long getIdle() {
        return this.getMax() - getValue().get();
    }

    @Override
    public String toString() {
        return "Segment(" + "value:" +
                value +
                ",max:" +
                max +
                ",step:" +
                step +
                ")";
    }

    public int getRandomStep() {
        return randomStep;
    }

    public void setRandomStep(int randomStep) {
        this.randomStep = randomStep;
    }

    /**
     * Check if current segment is full
     *
     * @return true if segment has no more IDs available
     */
    public boolean isFull() {
        return value.get() >= max;
    }

    /**
     * Update segment with new values (thread-safe)
     *
     * @param newValue new starting value
     * @param newMax   new maximum value
     * @param newStep  new step size
     */
    public synchronized void updateSegment(long newValue, long newMax, int newStep) {
        this.value.set(newValue);
        this.max = newMax;
        this.step = newStep;
    }
}
