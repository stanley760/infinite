package io.adana.infinite.framework.etcd.api;

import io.adana.infinite.framework.etcd.domain.WatchEvent;

/**
 * Lifecycle listener for etcd watches: receives events, stream errors and termination notices.
 * Deliberately not a functional interface (three callbacks).
 *
 * @author stanley
 * @date 2026-08-17
 */
public interface EtcdWatchListener {

    /** Called for every watch event delivered by etcd */
    void onEvent(WatchEvent event);

    /** Called when the watch stream fails; the watch is cleaned up before this callback */
    void onError(Throwable error);

    /** Called when the watch is closed and no further events will be delivered */
    void onClosed();
}
