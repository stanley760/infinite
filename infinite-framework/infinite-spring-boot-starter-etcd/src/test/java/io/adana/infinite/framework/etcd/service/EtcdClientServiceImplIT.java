package io.adana.infinite.framework.etcd.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

import io.adana.infinite.framework.etcd.api.EtcdTransaction;
import io.adana.infinite.framework.etcd.domain.EtcdProperties;
import io.adana.infinite.framework.etcd.domain.KeyValue;
import io.adana.infinite.framework.etcd.domain.WatchEvent;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/**
 * Integration tests for {@link EtcdClientServiceImpl} against a real etcd server started via
 * Testcontainers. Requires a Docker daemon; named *IT so surefire does not run it during normal
 * builds.
 *
 * @author stanley
 * @date 2026-08-16
 */
@Testcontainers(disabledWithoutDocker = true)
class EtcdClientServiceImplIT {

    @Container
    private static final GenericContainer<?> ETCD =
            new GenericContainer<>(DockerImageName.parse("quay.io/coreos/etcd:v3.5.17"))
                    .withCommand(
                            "etcd",
                            "--listen-client-urls=http://0.0.0.0:2379",
                            "--advertise-client-urls=http://0.0.0.0:2379")
                    .withExposedPorts(2379);

    private EtcdClientServiceImpl client;

    /** Poll a condition for up to 5 seconds, failing the test if it never holds */
    private static void awaitTrue(String description, Supplier<Boolean> condition)
            throws InterruptedException {
        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            if (Boolean.TRUE.equals(condition.get())) {
                return;
            }
            TimeUnit.MILLISECONDS.sleep(100);
        }
        fail("timeout waiting for: " + description);
    }

    @BeforeEach
    void setUp() {
        EtcdProperties properties = new EtcdProperties();
        properties.setEnable(true);
        properties.setEndpoints("http://" + ETCD.getHost() + ":" + ETCD.getMappedPort(2379));
        properties.getMetrics().setEnabled(false);
        properties.getRetry().setEnabled(false);
        client = new EtcdClientServiceImpl(properties);
    }

    @AfterEach
    void tearDown() {
        if (client != null) {
            client.close();
        }
    }

    @Test
    @Timeout(30)
    void putGetDeleteRoundTrip() throws Exception {
        client.put("/it/kv/hello", "world").get();

        KeyValue kv = client.get("/it/kv/hello").get();
        assertThat(kv).isNotNull();
        assertThat(kv.getValue()).isEqualTo("world");

        client.delete("/it/kv/hello").get();
        assertThat(client.get("/it/kv/hello").get()).isNull();
        assertThat(client.exists("/it/kv/hello").get()).isFalse();
    }

    @Test
    @Timeout(30)
    void prefixOperations() throws Exception {
        client.put("/it/prefix/a", "1").get();
        client.put("/it/prefix/b", "2").get();
        client.put("/it/other/c", "3").get();

        List<KeyValue> kvs = client.getPrefix("/it/prefix/").get();
        assertThat(kvs).hasSize(2);

        List<String> keys = client.getKeysByPrefix("/it/prefix/").get();
        assertThat(keys).containsExactlyInAnyOrder("/it/prefix/a", "/it/prefix/b");

        Long deleted = client.deletePrefix("/it/prefix/").get();
        assertThat(deleted).isEqualTo(2L);
        assertThat(client.getPrefix("/it/prefix/").get()).isEmpty();
    }

    @Test
    @Timeout(30)
    void transactionCompareAndSwap() throws Exception {
        client.put("/it/cas/counter", "100").get();

        EtcdTransaction swap =
                EtcdTransaction.createCompareAndSwap("/it/cas/counter", "100", "101");
        assertThat(client.executeTransaction(swap).get()).isTrue();
        assertThat(client.get("/it/cas/counter").get().getValue()).isEqualTo("101");

        // second CAS with the stale expected value must fail
        EtcdTransaction staleSwap =
                EtcdTransaction.createCompareAndSwap("/it/cas/counter", "100", "102");
        assertThat(client.executeTransaction(staleSwap).get()).isFalse();
        assertThat(client.get("/it/cas/counter").get().getValue()).isEqualTo("101");
    }

    @Test
    @Timeout(30)
    void leaseLifecycleRemovesKeysOnRevoke() throws Exception {
        Long leaseId = client.grantLease(30).get();
        client.putWithLease("/it/lease/node", "data", leaseId).get();
        assertThat(client.exists("/it/lease/node").get()).isTrue();

        client.revokeLease(leaseId).get();

        awaitTrue(
                "key bound to revoked lease should disappear",
                () -> {
                    try {
                        return client.get("/it/lease/node").get() == null;
                    } catch (Exception e) {
                        return false;
                    }
                });
    }

    @Test
    @Timeout(30)
    void autoRenewalKeepsLeaseAlive() throws Exception {
        Long leaseId = client.grantLease(5).get();
        String taskId = client.startAutoRenewal(leaseId).get();
        assertThat(taskId).isNotBlank();

        client.putWithLease("/it/lease/renewed", "data", leaseId).get();

        // wait longer than the lease TTL: the key can only still exist if keep-alive renewed it
        TimeUnit.SECONDS.sleep(8);
        assertThat(client.exists("/it/lease/renewed").get()).isTrue();

        client.stopAutoRenewal(taskId).get();
        client.revokeLease(leaseId).get();
    }

    @Test
    @Timeout(30)
    void watchPrefixReceivesPutAndDeleteEvents() throws Exception {
        List<WatchEvent> events = new CopyOnWriteArrayList<>();
        CountDownLatch eventLatch = new CountDownLatch(2);

        String watchId =
                client.watchPrefix(
                                "/it/watch/",
                                event -> {
                                    events.add(event);
                                    eventLatch.countDown();
                                })
                        .get();

        client.put("/it/watch/key1", "v1").get();
        client.delete("/it/watch/key1").get();

        assertThat(eventLatch.await(10, TimeUnit.SECONDS))
                .as("should receive PUT and DELETE events")
                .isTrue();
        assertThat(events.get(0).getEventType()).isEqualTo(WatchEvent.EventType.PUT);
        assertThat(events.get(0).getKey()).isEqualTo("/it/watch/key1");
        assertThat(events.get(0).getValue()).isEqualTo("v1");
        assertThat(events.get(0).getPrevValue())
                .as("first creation has no previous value")
                .isNull();
        assertThat(events.get(1).getEventType()).isEqualTo(WatchEvent.EventType.DELETE);
        assertThat(events.get(1).getValue()).as("DELETE events carry no value").isNull();
        assertThat(events.get(1).getPrevValue())
                .as("DELETE events expose the previous value")
                .isEqualTo("v1");

        client.cancelWatch(watchId).get();

        // after cancellation no further events must be delivered
        int sizeAfterCancel = events.size();
        client.put("/it/watch/key2", "v2").get();
        TimeUnit.SECONDS.sleep(2);
        assertThat(events).hasSize(sizeAfterCancel);
    }
}
