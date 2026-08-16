package io.adana.infinite.framework.etcd.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.google.protobuf.ByteString;
import io.adana.infinite.framework.etcd.api.EtcdTransaction;
import io.adana.infinite.framework.etcd.api.EtcdWatchListener;
import io.adana.infinite.framework.etcd.domain.EtcdProperties;
import io.adana.infinite.framework.etcd.domain.WatchEvent;
import io.etcd.jetcd.ByteSequence;
import io.etcd.jetcd.Client;
import io.etcd.jetcd.KV;
import io.etcd.jetcd.Lease;
import io.etcd.jetcd.Txn;
import io.etcd.jetcd.Watch;
import io.etcd.jetcd.kv.GetResponse;
import io.etcd.jetcd.kv.TxnResponse;
import io.etcd.jetcd.lease.LeaseKeepAliveResponse;
import io.etcd.jetcd.op.Cmp;
import io.etcd.jetcd.op.CmpTarget;
import io.etcd.jetcd.op.Op;
import io.etcd.jetcd.options.WatchOption;
import io.etcd.jetcd.support.CloseableClient;
import io.etcd.jetcd.watch.WatchResponse;
import io.grpc.stub.StreamObserver;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Unit tests for {@link EtcdClientServiceImpl} covering watch lifecycle, lease keep-alive,
 * transaction compare-target mapping and TLS fail-fast behavior.
 *
 * @author stanley
 * @date 2026-08-16
 */
@ExtendWith(MockitoExtension.class)
class EtcdClientServiceImplTest {

    @Mock private Client client;
    @Mock private KV kvClient;
    @Mock private Lease leaseClient;
    @Mock private Watch watchClient;

    private EtcdClientServiceImpl newService() {
        EtcdProperties properties = new EtcdProperties();
        properties.setEnable(true);
        properties.setEndpoints("http://localhost:2379");
        properties.getMetrics().setEnabled(false);
        properties.getRetry().setEnabled(false);
        when(client.getKVClient()).thenReturn(kvClient);
        when(client.getLeaseClient()).thenReturn(leaseClient);
        when(client.getWatchClient()).thenReturn(watchClient);
        return new EtcdClientServiceImpl(properties, client);
    }

    // ==================== Transaction compare-target mapping ====================

    @Test
    void compareTargetsAreMappedToCorrectCmpTarget() {
        EtcdClientServiceImpl service = newService();
        Txn txn = mock(Txn.class);
        TxnResponse response =
                new TxnResponse(
                        io.etcd.jetcd.api.TxnResponse.newBuilder()
                                .setSucceeded(true)
                                .setHeader(
                                        io.etcd.jetcd.api.ResponseHeader.newBuilder()
                                                .setRevision(42))
                                .build(),
                        ByteSequence.EMPTY);
        when(kvClient.txn()).thenReturn(txn);
        when(txn.If(any(Cmp[].class))).thenReturn(txn);
        when(txn.Then(any(Op[].class))).thenReturn(txn);
        when(txn.Else(any(Op[].class))).thenReturn(txn);
        when(txn.commit()).thenReturn(CompletableFuture.completedFuture(response));

        EtcdTransaction transaction =
                EtcdTransaction.builder()
                        .conditions(
                                List.of(
                                        EtcdTransaction.TxnCondition.builder()
                                                .key("/k1")
                                                .target(
                                                        EtcdTransaction.TxnCondition.CompareTarget
                                                                .VALUE)
                                                .result(
                                                        EtcdTransaction.TxnCondition.CompareResult
                                                                .EQUAL)
                                                .compareValue("v")
                                                .build(),
                                        EtcdTransaction.TxnCondition.builder()
                                                .key("/k2")
                                                .target(
                                                        EtcdTransaction.TxnCondition.CompareTarget
                                                                .VERSION)
                                                .result(
                                                        EtcdTransaction.TxnCondition.CompareResult
                                                                .EQUAL)
                                                .compareRevision(2L)
                                                .build(),
                                        EtcdTransaction.TxnCondition.builder()
                                                .key("/k3")
                                                .target(
                                                        EtcdTransaction.TxnCondition.CompareTarget
                                                                .MOD_REVISION)
                                                .result(
                                                        EtcdTransaction.TxnCondition.CompareResult
                                                                .GREATER)
                                                .compareRevision(5L)
                                                .build(),
                                        EtcdTransaction.TxnCondition.builder()
                                                .key("/k4")
                                                .target(
                                                        EtcdTransaction.TxnCondition.CompareTarget
                                                                .CREATE_REVISION)
                                                .result(
                                                        EtcdTransaction.TxnCondition.CompareResult
                                                                .LESS)
                                                .compareRevision(9L)
                                                .build()))
                        .successOps(
                                List.of(
                                        EtcdTransaction.TxnOperation.builder()
                                                .opType(EtcdTransaction.TxnOperation.OpType.PUT)
                                                .key("/k1")
                                                .value("new-value")
                                                .build()))
                        .build();

        assertThat(service.executeTransaction(transaction).join()).isTrue();

        ArgumentCaptor<Cmp[]> cmpCaptor = ArgumentCaptor.forClass(Cmp[].class);
        verify(txn).If(cmpCaptor.capture());
        Cmp[] cmps = cmpCaptor.getValue();
        assertThat(cmps).hasSize(4);
        assertThat(ReflectionTestUtils.getField(cmps[0], "target"))
                .isInstanceOf(CmpTarget.ValueCmpTarget.class);
        assertThat(ReflectionTestUtils.getField(cmps[1], "target"))
                .isInstanceOf(CmpTarget.VersionCmpTarget.class);
        assertThat(ReflectionTestUtils.getField(cmps[2], "target"))
                .isInstanceOf(CmpTarget.ModRevisionCmpTarget.class);
        assertThat(ReflectionTestUtils.getField(cmps[3], "target"))
                .isInstanceOf(CmpTarget.CreateRevisionCmpTarget.class);
    }

    @Test
    void revisionComparisonWithoutRevisionIsRejected() {
        EtcdClientServiceImpl service = newService();
        EtcdTransaction transaction =
                EtcdTransaction.builder()
                        .conditions(
                                List.of(
                                        EtcdTransaction.TxnCondition.builder()
                                                .key("/k")
                                                .target(
                                                        EtcdTransaction.TxnCondition.CompareTarget
                                                                .MOD_REVISION)
                                                .result(
                                                        EtcdTransaction.TxnCondition.CompareResult
                                                                .EQUAL)
                                                .build()))
                        .successOps(
                                List.of(
                                        EtcdTransaction.TxnOperation.builder()
                                                .opType(EtcdTransaction.TxnOperation.OpType.PUT)
                                                .key("/k")
                                                .value("v")
                                                .build()))
                        .build();

        assertThatThrownBy(() -> service.executeTransaction(transaction).join())
                .isInstanceOf(CompletionException.class)
                .hasRootCauseInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void transactionWithEmptyOpsIsSafe() {
        EtcdClientServiceImpl service = newService();
        Txn txn = mock(Txn.class);
        TxnResponse response =
                new TxnResponse(
                        io.etcd.jetcd.api.TxnResponse.newBuilder()
                                .setSucceeded(true)
                                .setHeader(
                                        io.etcd.jetcd.api.ResponseHeader.newBuilder()
                                                .setRevision(1))
                                .build(),
                        ByteSequence.EMPTY);
        when(kvClient.txn()).thenReturn(txn);
        when(txn.If(any(Cmp[].class))).thenReturn(txn);
        when(txn.Then(any(Op[].class))).thenReturn(txn);
        when(txn.Else(any(Op[].class))).thenReturn(txn);
        when(txn.commit()).thenReturn(CompletableFuture.completedFuture(response));

        EtcdTransaction transaction =
                EtcdTransaction.builder()
                        .conditions(
                                List.of(
                                        EtcdTransaction.TxnCondition.builder()
                                                .key("/k")
                                                .target(
                                                        EtcdTransaction.TxnCondition.CompareTarget
                                                                .VALUE)
                                                .result(
                                                        EtcdTransaction.TxnCondition.CompareResult
                                                                .EQUAL)
                                                .compareValue("v")
                                                .build()))
                        .successOps(List.of())
                        .failureOps(List.of())
                        .build();

        assertThat(service.executeTransaction(transaction).join()).isTrue();
    }

    // ==================== Retry semantics ====================

    @Test
    void retryAttemptsEqualMaxAttempts() {
        EtcdProperties properties = new EtcdProperties();
        properties.setEnable(true);
        properties.setEndpoints("http://localhost:2379");
        properties.getMetrics().setEnabled(false);
        properties.getRetry().setEnabled(true);
        properties.getRetry().setMaxAttempts(3);
        properties.getRetry().setInitialBackoffMs(10);
        properties.getRetry().setMaxBackoffMs(50);
        when(client.getKVClient()).thenReturn(kvClient);
        when(client.getLeaseClient()).thenReturn(leaseClient);
        when(client.getWatchClient()).thenReturn(watchClient);
        EtcdClientServiceImpl service = new EtcdClientServiceImpl(properties, client);

        AtomicInteger calls = new AtomicInteger();
        when(kvClient.get(any(ByteSequence.class)))
                .thenAnswer(
                        inv -> {
                            if (calls.incrementAndGet() <= 2) {
                                CompletableFuture<GetResponse> failed = new CompletableFuture<>();
                                failed.completeExceptionally(
                                        new RuntimeException("UNAVAILABLE: etcd unreachable"));
                                return failed;
                            }
                            return CompletableFuture.completedFuture(
                                    new GetResponse(
                                            io.etcd.jetcd.api.RangeResponse.getDefaultInstance(),
                                            ByteSequence.EMPTY));
                        });

        assertThat(service.get("/retry-key").join()).isNull();
        assertThat(calls.get()).isEqualTo(3);
    }

    // ==================== Watch lifecycle ====================

    @Test
    void watchKeyTracksWatcherAndCancelClosesIt() {
        EtcdClientServiceImpl service = newService();
        Watch.Watcher watcher = mock(Watch.Watcher.class);
        when(watchClient.watch(
                        any(ByteSequence.class), any(WatchOption.class), any(Watch.Listener.class)))
                .thenReturn(watcher);

        String watchId = service.watchKey("/config/app", event -> {}).join();

        assertThat(watchId).isNotBlank();

        service.cancelWatch(watchId).join();

        verify(watcher).close();
    }

    @Test
    void watchPrefixPassesPrefixOption() {
        EtcdClientServiceImpl service = newService();
        Watch.Watcher watcher = mock(Watch.Watcher.class);
        when(watchClient.watch(
                        any(ByteSequence.class), any(WatchOption.class), any(Watch.Listener.class)))
                .thenReturn(watcher);

        service.watchPrefix("/services/", event -> {}).join();

        ArgumentCaptor<WatchOption> optionCaptor = ArgumentCaptor.forClass(WatchOption.class);
        verify(watchClient)
                .watch(any(ByteSequence.class), optionCaptor.capture(), any(Watch.Listener.class));
        assertThat(optionCaptor.getValue().isPrefix()).isTrue();
        assertThat(optionCaptor.getValue().isPrevKV()).isTrue();
    }

    /**
     * jetcd 0.7.7 has no onWatchRegistered callback, so the returned future completes once the
     * watcher is created (and would complete exceptionally if an error arrived before that).
     */
    @Test
    void watchFutureCompletesWithWatchIdOnceWatcherCreated() {
        EtcdClientServiceImpl service = newService();
        Watch.Watcher watcher = mock(Watch.Watcher.class);
        when(watchClient.watch(
                        any(ByteSequence.class), any(WatchOption.class), any(Watch.Listener.class)))
                .thenReturn(watcher);

        CompletableFuture<String> future = service.watchKey("/config/app", event -> {});

        assertThat(future).isDone();
        assertThat(future.join()).isNotBlank();
    }

    @Test
    void watchErrorBeforeRegistrationFailsFuture() {
        EtcdClientServiceImpl service = newService();
        Watch.Watcher watcher = mock(Watch.Watcher.class);
        when(watchClient.watch(
                        any(ByteSequence.class), any(WatchOption.class), any(Watch.Listener.class)))
                .thenAnswer(
                        inv -> {
                            // error arrives before the watch registration completes
                            Watch.Listener jetcdListener = inv.getArgument(2);
                            jetcdListener.onError(new IllegalStateException("boom"));
                            return watcher;
                        });

        CompletableFuture<String> future = service.watchKey("/k", event -> {});

        assertThat(future).isCompletedExceptionally();
    }

    @Test
    void watchListenerReceivesErrorNotification() {
        EtcdClientServiceImpl service = newService();
        Watch.Watcher watcher = mock(Watch.Watcher.class);
        ArgumentCaptor<Watch.Listener> listenerCaptor =
                ArgumentCaptor.forClass(Watch.Listener.class);
        when(watchClient.watch(
                        any(ByteSequence.class), any(WatchOption.class), listenerCaptor.capture()))
                .thenReturn(watcher);

        AtomicBoolean errorNotified = new AtomicBoolean(false);
        String watchId =
                service.watchKey(
                                "/k",
                                new EtcdWatchListener() {
                                    @Override
                                    public void onEvent(WatchEvent event) {}

                                    @Override
                                    public void onError(Throwable error) {
                                        errorNotified.set(true);
                                    }

                                    @Override
                                    public void onClosed() {}
                                })
                        .join();

        listenerCaptor.getValue().onError(new RuntimeException("boom"));

        assertThat(errorNotified).isTrue();
        // the watcher entry was cleaned up, so cancelling the id now fails
        assertThatThrownBy(() -> service.cancelWatch(watchId).join())
                .isInstanceOf(CompletionException.class)
                .hasCauseInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deleteEventValueIsNull() {
        EtcdClientServiceImpl service = newService();
        Watch.Watcher watcher = mock(Watch.Watcher.class);
        ArgumentCaptor<Watch.Listener> listenerCaptor =
                ArgumentCaptor.forClass(Watch.Listener.class);
        when(watchClient.watch(
                        any(ByteSequence.class), any(WatchOption.class), listenerCaptor.capture()))
                .thenReturn(watcher);

        AtomicReference<WatchEvent> received = new AtomicReference<>();
        service.watchKey(
                        "/k",
                        new EtcdWatchListener() {
                            @Override
                            public void onEvent(WatchEvent event) {
                                received.set(event);
                            }

                            @Override
                            public void onError(Throwable error) {}

                            @Override
                            public void onClosed() {}
                        })
                .join();

        io.etcd.jetcd.KeyValue kv =
                new io.etcd.jetcd.KeyValue(
                        io.etcd.jetcd.api.KeyValue.newBuilder()
                                .setKey(ByteString.copyFromUtf8("/k"))
                                .setValue(ByteString.copyFromUtf8(""))
                                .setModRevision(5)
                                .build(),
                        ByteSequence.EMPTY);
        io.etcd.jetcd.KeyValue prevKv =
                new io.etcd.jetcd.KeyValue(
                        io.etcd.jetcd.api.KeyValue.newBuilder()
                                .setKey(ByteString.copyFromUtf8("/k"))
                                .setValue(ByteString.copyFromUtf8("v1"))
                                .setModRevision(4)
                                .build(),
                        ByteSequence.EMPTY);
        WatchResponse response = mock(WatchResponse.class);
        when(response.getEvents())
                .thenReturn(
                        List.of(
                                new io.etcd.jetcd.watch.WatchEvent(
                                        kv,
                                        prevKv,
                                        io.etcd.jetcd.watch.WatchEvent.EventType.DELETE)));

        listenerCaptor.getValue().onNext(response);

        assertThat(received.get()).isNotNull();
        assertThat(received.get().getEventType()).isEqualTo(WatchEvent.EventType.DELETE);
        assertThat(received.get().getValue()).isNull();
        assertThat(received.get().getPrevValue()).isEqualTo("v1");
    }

    @Test
    void cancelUnknownWatchIdFails() {
        EtcdClientServiceImpl service = newService();

        assertThatThrownBy(() -> service.cancelWatch("unknown").join())
                .isInstanceOf(CompletionException.class)
                .hasCauseInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void watchCreationFailureReturnsFailedFuture() {
        EtcdClientServiceImpl service = newService();
        when(watchClient.watch(
                        any(ByteSequence.class), any(WatchOption.class), any(Watch.Listener.class)))
                .thenThrow(new IllegalStateException("watch failed"));

        CompletableFuture<String> future = service.watchKey("/k", event -> {});

        assertThat(future).isCompletedExceptionally();
    }

    // ==================== Lease keep-alive ====================

    @Test
    @SuppressWarnings("unchecked")
    void startAutoRenewalDelegatesToJetcdKeepAliveStream() {
        EtcdClientServiceImpl service = newService();
        CloseableClient keepAlive = mock(CloseableClient.class);
        when(leaseClient.keepAlive(eq(42L), any(StreamObserver.class))).thenReturn(keepAlive);

        String taskId = service.startAutoRenewal(42L).join();

        assertThat(taskId).isNotBlank();
        verify(leaseClient).keepAlive(eq(42L), any(StreamObserver.class));

        service.stopAutoRenewal(taskId).join();

        verify(keepAlive).close();
    }

    @Test
    void stopAutoRenewalWithUnknownTaskIdIsNoop() {
        EtcdClientServiceImpl service = newService();

        assertThat(service.stopAutoRenewal("unknown").join()).isNull();
    }

    @Test
    @Timeout(10)
    @SuppressWarnings("unchecked")
    void keepAliveStreamIsRebuiltOnError() throws Exception {
        EtcdClientServiceImpl service = newService();
        AtomicReference<StreamObserver<LeaseKeepAliveResponse>> capturedObserver =
                new AtomicReference<>();
        AtomicInteger openedStreams = new AtomicInteger();
        when(leaseClient.keepAlive(eq(42L), any(StreamObserver.class)))
                .thenAnswer(
                        inv -> {
                            openedStreams.incrementAndGet();
                            capturedObserver.set(inv.getArgument(1));
                            return mock(CloseableClient.class);
                        });

        String taskId = service.startAutoRenewal(42L).join();
        assertThat(taskId).isNotBlank();

        // kill the first stream; the initial rebuild backoff is 1000ms
        capturedObserver.get().onError(new RuntimeException("connection reset"));

        long deadline = System.currentTimeMillis() + 5000;
        while (openedStreams.get() < 2 && System.currentTimeMillis() < deadline) {
            TimeUnit.MILLISECONDS.sleep(100);
        }

        verify(leaseClient, times(2)).keepAlive(eq(42L), any(StreamObserver.class));
    }

    @Test
    @Timeout(10)
    @SuppressWarnings("unchecked")
    void keepAliveRebuildStopsAfterCancel() throws Exception {
        EtcdClientServiceImpl service = newService();
        AtomicReference<StreamObserver<LeaseKeepAliveResponse>> capturedObserver =
                new AtomicReference<>();
        when(leaseClient.keepAlive(eq(42L), any(StreamObserver.class)))
                .thenAnswer(
                        inv -> {
                            capturedObserver.set(inv.getArgument(1));
                            return mock(CloseableClient.class);
                        });

        String taskId = service.startAutoRenewal(42L).join();
        service.stopAutoRenewal(taskId).join();

        // a stream error arriving after cancellation must not trigger a rebuild
        capturedObserver.get().onError(new RuntimeException("connection reset"));

        // the initial rebuild backoff is 1000ms: 3s is enough to detect an unwanted rebuild
        long deadline = System.currentTimeMillis() + 3000;
        while (System.currentTimeMillis() < deadline) {
            TimeUnit.MILLISECONDS.sleep(100);
        }

        verify(leaseClient, times(1)).keepAlive(eq(42L), any(StreamObserver.class));
    }

    // ==================== TLS fail-fast ====================

    @Test
    void sslWithoutCaPathOrSkipVerifyFailsFast() {
        EtcdProperties properties = new EtcdProperties();
        properties.setEnable(true);
        properties.setEndpoints("http://localhost:2379");
        properties.setSslEnabled(true);
        properties.getMetrics().setEnabled(false);

        assertThatThrownBy(() -> new EtcdClientServiceImpl(properties))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ca-path");
    }

    // ==================== Shutdown ====================

    @Test
    @SuppressWarnings("unchecked")
    void closeClosesWatchersAndKeepAliveStreams() {
        EtcdClientServiceImpl service = newService();
        Watch.Watcher watcher = mock(Watch.Watcher.class);
        when(watchClient.watch(
                        any(ByteSequence.class), any(WatchOption.class), any(Watch.Listener.class)))
                .thenReturn(watcher);
        CloseableClient keepAlive = mock(CloseableClient.class);
        when(leaseClient.keepAlive(eq(1L), any(StreamObserver.class))).thenReturn(keepAlive);

        service.watchKey("/k", event -> {}).join();
        service.startAutoRenewal(1L).join();

        service.close();

        verify(watcher).close();
        verify(keepAlive).close();
    }
}
