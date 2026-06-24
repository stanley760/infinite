package io.adana.infinite.framework.cache.lettuce;

import io.adana.infinite.framework.cache.common.config.init.ExternalCacheAutoInitialize;
import io.adana.infinite.framework.cache.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.core.domain.ConfigProperty;
import io.adana.infinite.framework.cache.core.exception.CacheConfigException;
import io.adana.infinite.framework.cache.lettuce.builder.LettuceRedisCacheBuilder;
import io.adana.infinite.framework.cache.lettuce.codec.LettuceRedisCacheCodec;
import io.adana.infinite.framework.cache.lettuce.condition.LettuceCondition;
import io.adana.infinite.framework.cache.lettuce.manager.LettuceRedisConnectionManager;
import io.lettuce.core.*;
import io.lettuce.core.api.StatefulConnection;
import io.lettuce.core.cluster.ClusterClientOptions;
import io.lettuce.core.cluster.ClusterTopologyRefreshOptions;
import io.lettuce.core.cluster.RedisClusterClient;
import io.lettuce.core.cluster.api.StatefulRedisClusterConnection;
import io.lettuce.core.masterreplica.MasterReplica;
import io.lettuce.core.masterreplica.StatefulRedisMasterReplicaConnection;
import io.lettuce.core.pubsub.StatefulRedisPubSubConnection;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Conditional;

/**
 * @author stanley
 * @description:
 * @date 2025-06-13 16:09
 * @version 1.0
 */
@AutoConfiguration
@Conditional(LettuceCondition.class)
public class LettuceCacheAutoConfiguration
        extends ExternalCacheAutoInitialize<LettuceRedisCacheBuilder> {

    @Override
    public List<String> getCacheTypes() {
        return List.of(CacheConstant.LETTUCE);
    }

    @Override
    public LettuceRedisCacheBuilder initCache(ConfigProperty property, String prefix) {
        Map<String, Object> map = property.subTree("uri").getProperties();
        String readFromStr = property.getProperty("readFrom");
        String mode = property.getProperty("mode");
        long asyncResultTimeoutInMillis =
                property.getProperty(
                        "asyncResultTimeoutInMillis",
                        CacheConstant.ASYNC_RESULT_TIMEOUT.toMillis());
        boolean enablePubSub = super.parseBroadcastChannel(property) != null;
        ReadFrom readFrom = null;
        if (readFromStr != null) {
            readFrom = ReadFrom.valueOf(readFromStr.trim());
        }

        AbstractRedisClient client;
        StatefulConnection<byte[], byte[]> connection;
        StatefulRedisPubSubConnection<byte[], byte[]> pubSubConnection = null;
        if (map == null || map.isEmpty()) {
            throw new CacheConfigException("lettuce uri is required");
        } else {
            List<RedisURI> uriList =
                    map.values().stream()
                            .map(k -> RedisURI.create(URI.create(k.toString())))
                            .collect(Collectors.toList());

            if ("Cluster".equalsIgnoreCase(mode)) {
                RedisClusterClient clusterClient = RedisClusterClient.create(uriList);
                client = clusterClient;
                connection = createClusterConnection(property, readFrom, clusterClient);
                if (enablePubSub) {
                    pubSubConnection =
                            createClusterPubSubConnection(property, readFrom, clusterClient);
                }
            } else {
                RedisClient redisClient = RedisClient.create();
                client = redisClient;
                redisClient.setOptions(
                        ClientOptions.builder()
                                .disconnectedBehavior(
                                        ClientOptions.DisconnectedBehavior.REJECT_COMMANDS)
                                .build());
                StatefulRedisMasterReplicaConnection<byte[], byte[]> c =
                        MasterReplica.connect(redisClient, new LettuceRedisCacheCodec<>(), uriList);
                if (readFrom != null) {
                    c.setReadFrom(readFrom);
                }
                connection = c;
                if (enablePubSub) {
                    pubSubConnection =
                            redisClient.connectPubSub(
                                    new LettuceRedisCacheCodec<>(), uriList.get(0));
                }
            }
        }

        LettuceRedisCacheBuilder externalCacheBuilder =
                LettuceRedisCacheBuilder.newBuilder()
                        .connection(connection)
                        .pubSubConnection(pubSubConnection)
                        .redisClient(client)
                        .asyncResultTimeoutInMillis(asyncResultTimeoutInMillis);
        parseGeneralConfig(externalCacheBuilder, property);

        // eg: "remote.default.client"
        autoConfigureBeans.getCustomContainer().put(prefix + ".client", client);
        LettuceRedisConnectionManager<byte[], byte[]> m =
                LettuceRedisConnectionManager.defaultManager();
        m.init(client, connection);
        autoConfigureBeans.getCustomContainer().put(prefix + ".connection", m.connection(client));
        autoConfigureBeans.getCustomContainer().put(prefix + ".commands", m.commands(client));
        autoConfigureBeans
                .getCustomContainer()
                .put(prefix + ".asyncCommands", m.asyncCommands(client));
        autoConfigureBeans
                .getCustomContainer()
                .put(prefix + ".reactiveCommands", m.reactiveCommands(client));
        return externalCacheBuilder;
    }

    private void configureClusterClientOptions(RedisClusterClient client, ConfigProperty ct) {
        int enablePeriodicRefresh = ct.getProperty("enablePeriodicRefresh", 60);
        boolean enableAllAdaptiveRefreshTriggers =
                ct.getProperty("enableAllAdaptiveRefreshTriggers", true);
        ClusterTopologyRefreshOptions.Builder topologyOptionBuilder =
                ClusterTopologyRefreshOptions.builder();
        if (enablePeriodicRefresh > 0) {
            topologyOptionBuilder.enablePeriodicRefresh(Duration.ofSeconds(enablePeriodicRefresh));
        }
        if (enableAllAdaptiveRefreshTriggers) {
            topologyOptionBuilder.enableAllAdaptiveRefreshTriggers();
        }

        ClusterClientOptions options =
                ClusterClientOptions.builder()
                        .topologyRefreshOptions(topologyOptionBuilder.build())
                        .disconnectedBehavior(ClientOptions.DisconnectedBehavior.REJECT_COMMANDS)
                        .build();
        client.setOptions(options);
    }

    private StatefulRedisClusterConnection<byte[], byte[]> createClusterConnection(
            ConfigProperty ct, ReadFrom readFrom, RedisClusterClient client) {
        configureClusterClientOptions(client, ct);
        StatefulRedisClusterConnection<byte[], byte[]> connection =
                client.connect(new LettuceRedisCacheCodec<>());
        if (readFrom != null) {
            connection.setReadFrom(readFrom);
        }
        return connection;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private StatefulRedisPubSubConnection<byte[], byte[]> createClusterPubSubConnection(
            ConfigProperty ct, ReadFrom readFrom, RedisClusterClient client) {
        configureClusterClientOptions(client, ct);
        StatefulRedisClusterConnection<byte[], byte[]> connection =
                client.connect(new LettuceRedisCacheCodec<>());
        if (readFrom != null) {
            connection.setReadFrom(readFrom);
        }
        return (StatefulRedisPubSubConnection) connection;
    }
}
