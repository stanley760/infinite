package io.adana.infinite.framework.nacos.enums;

import io.adana.infinite.framework.nacos.domain.CustomerNacosConfigProperties;
import io.adana.infinite.framework.nacos.domain.NacosConstant;
import io.adana.infinite.framework.nacos.util.NacosUtil;
import lombok.Getter;

/**
 * @author sakura @
 */
@Getter
public enum EnvironmentEnum {

    /** development */
    dev(new ConfigEnv[] {CommonExtConfigEnum.dev, CommonSharedConfigEnum.dev}),

    /** testing */
    test(new ConfigEnv[] {CommonExtConfigEnum.test, CommonSharedConfigEnum.test}),

    /** production */
    prod(new ConfigEnv[] {CommonExtConfigEnum.prod, CommonSharedConfigEnum.prod}),
    ;

    private final ConfigEnv[] configs;

    EnvironmentEnum(ConfigEnv[] configs) {
        this.configs = configs;
    }

    /** the Enumeration Class about Extend Configurations. */
    public enum CommonExtConfigEnum implements ConfigEnv {

        /** the environment of development. */
        dev(
                NacosUtil.create(
                        NacosConstant.COMMON_EXT_CONFIG_NAME,
                        NacosConstant.DEFAULT_GROUP,
                        NacosConstant.ENV_DEV)),
        /** the environment of testing. */
        test(
                NacosUtil.create(
                        NacosConstant.COMMON_EXT_CONFIG_NAME,
                        NacosConstant.DEFAULT_GROUP,
                        NacosConstant.ENV_TEST)),

        /** the environment of production. */
        prod(
                NacosUtil.create(
                        NacosConstant.COMMON_EXT_CONFIG_NAME,
                        NacosConstant.DEFAULT_GROUP,
                        NacosConstant.ENV_PROD)),
        ;

        private final CustomerNacosConfigProperties.Config extendConfig;

        CommonExtConfigEnum(CustomerNacosConfigProperties.Config extendConfig) {
            this.extendConfig = extendConfig;
        }

        @Override
        public CustomerNacosConfigProperties.Config getExtendConfig() {
            return this.extendConfig;
        }

        /**
         * Notice: there is which about some extend Configurations, So we just do new Object of
         * Config and do nothing else.
         *
         * @return {@link CustomerNacosConfigProperties.Config}
         */
        @Override
        public CustomerNacosConfigProperties.Config getSharedConfig() {
            return NacosUtil.create();
        }
    }

    /** the Enumeration Class about Shared Configurations. */
    public enum CommonSharedConfigEnum implements ConfigEnv {

        /** the environment of development. */
        dev(
                NacosUtil.create(
                        NacosConstant.COMMON_SHARED_CONFIG_NAME,
                        NacosConstant.DEFAULT_GROUP,
                        NacosConstant.ENV_DEV)),
        /** the environment of testing. */
        test(
                NacosUtil.create(
                        NacosConstant.COMMON_SHARED_CONFIG_NAME,
                        NacosConstant.DEFAULT_GROUP,
                        NacosConstant.ENV_TEST)),

        /** the environment of production. */
        prod(
                NacosUtil.create(
                        NacosConstant.COMMON_SHARED_CONFIG_NAME,
                        NacosConstant.DEFAULT_GROUP,
                        NacosConstant.ENV_PROD)),
        ;

        private final CustomerNacosConfigProperties.Config sharedConfig;

        CommonSharedConfigEnum(CustomerNacosConfigProperties.Config sharedConfig) {
            this.sharedConfig = sharedConfig;
        }

        @Override
        public CustomerNacosConfigProperties.Config getExtendConfig() {
            return NacosUtil.create();
        }

        @Override
        public CustomerNacosConfigProperties.Config getSharedConfig() {
            return this.sharedConfig;
        }
    }
}
