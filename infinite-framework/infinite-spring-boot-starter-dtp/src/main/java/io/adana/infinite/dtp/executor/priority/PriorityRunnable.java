
package io.adana.infinite.dtp.executor.priority;

import lombok.Getter;

/**
 * PriorityRunnable related
 *
 * @author <a href = "mailto:kamtohung@gmail.com">KamTo Hung</a>
 * @since 1.1.7
 */
public class PriorityRunnable implements Priority, Runnable {

    private final Runnable runnable;

    @Getter
    private final int priority;

    private PriorityRunnable(Runnable runnable, int priority) {
        this.runnable = runnable;
        this.priority = priority;
    }

    @Override
    public void run() {
        this.runnable.run();
    }

    public static PriorityRunnable of(Runnable runnable, int priority) {
        return new PriorityRunnable(runnable, priority);
    }

}
