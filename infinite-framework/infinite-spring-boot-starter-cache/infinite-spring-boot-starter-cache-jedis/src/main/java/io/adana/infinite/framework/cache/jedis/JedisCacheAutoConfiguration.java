package io.adana.infinite.framework.cache.jedis;

import io.adana.infinite.framework.cache.common.config.init.ExternalCacheAutoInitialize;
import io.adana.infinite.framework.cache.core.builder.CacheBuilder;
import io.adana.infinite.framework.cache.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.core.domain.ConfigProperty;
import io.adana.infinite.framework.cache.core.exception.CacheConfigException;
import io.adana.infinite.framework.cache.jedis.builder.JedisCacheBuilder;
import io.adana.infinite.framework.cache.jedis.condition.JedisCondition;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.*;
import java.util.stream.Collectors;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;
import org.springframework.beans.PropertyValues;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Conditional;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.util.ClassUtils;
import redis.clients.jedis.*;
import redis.clients.jedis.util.Pool;

/**
 * @author stanley
 * @description: auto Configuration for Jedis Client
 * @date 2025-05-26 16:49
 * @version 1.0
 */
@AutoConfiguration
@Component
@ConditionalOnClass({Jedis.class, JedisCacheBuilder.class})
@Conditional(JedisCondition.class)
@SuppressWarnings({"unchecked", "rawtypes"})
public class JedisCacheAutoConfiguration extends ExternalCacheAutoInitialize<JedisCacheBuilder> {
    @Override
    public List<String> getCacheTypes() {
        return List.of(CacheConstant.JEDIS);
    }

    @Override
    public CacheBuilder<JedisCacheBuilder> initCache(ConfigProperty property, String prefix) {
        Object jedisObj = parsePool(property);
        boolean readFromSlave =
                Boolean.parseBoolean(property.getProperty("readFromSlave", "False"));

        JedisCacheBuilder builder = JedisCacheBuilder.newBuilder().readFromSlave(readFromSlave);
        if (jedisObj instanceof Pool) {
            builder.setJedisPool((Pool<Jedis>) jedisObj);
        } else {
            builder.setJedis((UnifiedJedis) jedisObj);
        }

        ConfigProperty slaves = property.subTree("slaves.");
        Set<String> slaveNames = slaves.directChildrenKeys();
        if (!slaveNames.isEmpty()) {
            List<Object> slavesObjects = new ArrayList<>();
            int[] slavesWeights = new int[slaveNames.size()];
            int i = 0;
            for (String slaveName : slaveNames) {
                ConfigProperty slaveConfig = slaves.subTree(slaveName + ".");
                slavesObjects.add(parsePool(slaveConfig));
                slavesWeights[i] = Integer.parseInt(slaveConfig.getProperty("weight", "100"));
                i++;
            }

            builder.setSlaveReadWeights(slavesWeights);
            if (slavesObjects.get(0) instanceof Pool) {
                builder.setJedisSlavePools(slavesObjects.toArray(new Pool[0]));
            } else {
                builder.setSlaves(slavesObjects.toArray(new UnifiedJedis[0]));
            }
        }

        parseGeneralConfig(builder, property);

        // eg: "jedisPool.remote.default"
        autoConfigureBeans.getCustomContainer().put("jedisPool." + prefix, jedisObj);
        if (jedisObj instanceof UnifiedJedis) {
            autoConfigureBeans.getCustomContainer().put("jedis." + prefix, jedisObj);
        }

        return builder;
    }

    private Object parsePool(ConfigProperty property) {
        GenericObjectPoolConfig poolConfig = parsePoolConfig(property);

        Map<String, Object> cluster = property.subTree("cluster").getProperties();
        String host = property.getProperty("host", (String) null);
        int port = Integer.parseInt(property.getProperty("port", "0"));
        int timeout =
                Integer.parseInt(
                        property.getProperty("timeout", String.valueOf(Protocol.DEFAULT_TIMEOUT)));
        int connectionTimeout =
                Integer.parseInt(
                        property.getProperty("connectionTimeout", String.valueOf(timeout)));
        int soTimeout =
                Integer.parseInt(property.getProperty("soTimeout", String.valueOf(timeout)));
        String user = property.getProperty("user", (String) null);
        String password = property.getProperty("password", (String) null);
        int database =
                Integer.parseInt(
                        property.getProperty(
                                "database", String.valueOf(Protocol.DEFAULT_DATABASE)));
        String clientName = property.getProperty("clientName", (String) null);
        boolean ssl = Boolean.parseBoolean(property.getProperty("ssl", "false"));

        String sentinels = property.getProperty("sentinels", (String) null);

        if (sentinels == null) {
            if (cluster == null || cluster.isEmpty()) {
                Objects.requireNonNull(host, "host is required");
                if (port == 0) {
                    throw new IllegalStateException("port is required");
                }
                return new JedisPool(
                        poolConfig,
                        host,
                        port,
                        connectionTimeout,
                        soTimeout,
                        user,
                        password,
                        database,
                        clientName,
                        ssl);
            } else {
                int maxAttempt = Integer.parseInt(property.getProperty("maxAttempt", "5"));
                Set<HostAndPort> hostAndPortSet =
                        cluster.values().stream()
                                .map(uri -> uri.toString().split(":"))
                                .map(
                                        hostAndPort ->
                                                new HostAndPort(
                                                        hostAndPort[0],
                                                        Integer.parseInt(hostAndPort[1])))
                                .collect(Collectors.toSet());
                return new JedisCluster(
                        hostAndPortSet,
                        connectionTimeout,
                        soTimeout,
                        maxAttempt,
                        user,
                        password,
                        clientName,
                        poolConfig,
                        ssl);
            }
        } else {
            String masterName = property.getProperty("masterName", (String) null);
            Objects.requireNonNull(masterName, "masterName is required");
            int sentinelConnectionTimeout =
                    Integer.parseInt(
                            property.getProperty(
                                    "sentinelConnectionTimeout", String.valueOf(2000)));
            int sentinelSoTimeout =
                    Integer.parseInt(
                            property.getProperty("sentinelSoTimeout", String.valueOf(2000)));
            String sentinelUser = property.getProperty("sentinelUser");
            String sentinelPassword = property.getProperty("sentinelPassword");
            String sentinelClientName = property.getProperty("sentinelClientName");
            String[] strings = sentinels.split(",");
            HashSet<String> sentinelsSet = new HashSet<>();
            for (String s : strings) {
                if (s != null && !s.trim().isEmpty()) {
                    sentinelsSet.add(s.trim());
                }
            }
            return new JedisSentinelPool(
                    masterName,
                    sentinelsSet,
                    poolConfig,
                    connectionTimeout,
                    soTimeout,
                    user,
                    password,
                    database,
                    clientName,
                    sentinelConnectionTimeout,
                    sentinelSoTimeout,
                    sentinelUser,
                    sentinelPassword,
                    sentinelClientName);
        }
    }

    private GenericObjectPoolConfig parsePoolConfig(ConfigProperty property) {
        try {
            // Spring Boot 2.0 removed RelaxedDataBinder class. Binder class not exists in 1.X
            if (ClassUtils.isPresent(
                    "org.springframework.boot.context.properties.bind.Binder",
                    this.getClass().getClassLoader())) {
                // Spring Boot 2.0+
                String prefix = property.subTree("poolConfig").getPrefix().toLowerCase();

                Class<?> binderClass =
                        Class.forName("org.springframework.boot.context.properties.bind.Binder");
                Class<?> bindableClass =
                        Class.forName("org.springframework.boot.context.properties.bind.Bindable");
                Class<?> bindResultClass =
                        Class.forName(
                                "org.springframework.boot.context.properties.bind.BindResult");
                Method getMethodOnBinder = binderClass.getMethod("get", Environment.class);
                Method getMethodOnBindResult = bindResultClass.getMethod("get");
                Method bindMethod = binderClass.getMethod("bind", String.class, bindableClass);
                Method ofMethod = bindableClass.getMethod("of", Class.class);
                Object binder = getMethodOnBinder.invoke(null, environment);
                Object bindable = ofMethod.invoke(null, GenericObjectPoolConfig.class);
                Object bindResult = bindMethod.invoke(binder, prefix, bindable);
                return (GenericObjectPoolConfig) getMethodOnBindResult.invoke(bindResult);
            } else {
                // Spring Boot 1.X
                GenericObjectPoolConfig poolConfig = new GenericObjectPoolConfig();
                Map<String, Object> props = property.subTree("poolConfig.").getProperties();

                Class<?> relaxedDataBinderClass =
                        Class.forName("org.springframework.boot.bind.RelaxedDataBinder");
                Class<?> mutablePropertyValuesClass =
                        Class.forName("org.springframework.beans.MutablePropertyValues");
                Constructor<?> c1 = relaxedDataBinderClass.getConstructor(Object.class);
                Constructor<?> c2 = mutablePropertyValuesClass.getConstructor(Map.class);
                Method bindMethod = relaxedDataBinderClass.getMethod("bind", PropertyValues.class);
                Object binder = c1.newInstance(poolConfig);
                bindMethod.invoke(binder, c2.newInstance(props));
                return poolConfig;
            }
        } catch (Throwable ex) {
            throw new CacheConfigException("parse poolConfig fail", ex);
        }
    }
}
