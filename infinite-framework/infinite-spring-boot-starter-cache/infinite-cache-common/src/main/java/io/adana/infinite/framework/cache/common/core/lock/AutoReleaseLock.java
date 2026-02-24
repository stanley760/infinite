package io.adana.infinite.framework.cache.common.core.lock;

/**
 * @author stanley
 */
public interface AutoReleaseLock extends AutoCloseable {
    /**
     * Release the lock use Java 7 try-with-resources.
     */
    @Override
    void close();
}
