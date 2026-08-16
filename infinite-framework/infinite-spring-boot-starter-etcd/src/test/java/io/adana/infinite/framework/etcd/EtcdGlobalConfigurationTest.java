package io.adana.infinite.framework.etcd;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import io.adana.infinite.framework.etcd.api.EtcdClientApi;
import io.adana.infinite.framework.etcd.service.EtcdClientServiceImpl;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/**
 * Tests for {@link EtcdGlobalConfiguration} auto-configuration behavior.
 *
 * @author stanley
 * @date 2026-08-16
 */
class EtcdGlobalConfigurationTest {

    private final ApplicationContextRunner runner =
            new ApplicationContextRunner()
                    .withConfiguration(AutoConfigurations.of(EtcdGlobalConfiguration.class));

    @Test
    void disabledByDefaultRegistersNoBeans() {
        runner.run(
                context -> {
                    assertThat(context).doesNotHaveBean(EtcdClientApi.class);
                    assertThat(context).doesNotHaveBean(EtcdClientServiceImpl.class);
                });
    }

    @Test
    void enabledRegistersClientBeans() {
        runner.withPropertyValues(
                        "infinite.etcd.enable=true",
                        "infinite.etcd.endpoints=http://localhost:2379")
                .run(
                        context -> {
                            assertThat(context).hasSingleBean(EtcdClientApi.class);
                            assertThat(context).hasSingleBean(EtcdClientServiceImpl.class);
                        });
    }

    @Test
    void enabledWithoutEndpointsFailsValidation() {
        runner.withPropertyValues("infinite.etcd.enable=true")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void userDefinedClientApiBacksOffAutoConfiguration() {
        runner.withPropertyValues(
                        "infinite.etcd.enable=true",
                        "infinite.etcd.endpoints=http://localhost:2379")
                .withBean(
                        "customEtcdClientApi", EtcdClientApi.class, () -> mock(EtcdClientApi.class))
                .run(
                        context -> {
                            assertThat(context).hasSingleBean(EtcdClientApi.class);
                            assertThat(context).doesNotHaveBean(EtcdClientServiceImpl.class);
                        });
    }

    @Test
    void etcdClientUsesMicrometerWhenAvailable() {
        runner.withPropertyValues(
                        "infinite.etcd.enable=true",
                        "infinite.etcd.endpoints=http://localhost:2379")
                .withBean(MeterRegistry.class, SimpleMeterRegistry::new)
                .run(
                        context -> {
                            assertThat(context).hasSingleBean(EtcdClientServiceImpl.class);
                            MeterRegistry meterRegistry = context.getBean(MeterRegistry.class);
                            assertThat(meterRegistry.find("etcd.client.connected").gauge())
                                    .isNotNull();
                        });
    }
}
