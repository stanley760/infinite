package io.adana.infinite.framework.id.domain.segment;

import lombok.Getter;
import lombok.Setter;

import java.util.concurrent.atomic.AtomicLong;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/04/18 00:08
 **/
@Getter
public class Segment {
    private final SegmentBuffer buffer;
    @Setter
    private AtomicLong value = new AtomicLong(0);
    @Setter
    private volatile long max;
    @Setter
    private volatile int step;
    @Setter
    private volatile int randomStep;

    public Segment(SegmentBuffer buffer) {
        this.buffer = buffer;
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
