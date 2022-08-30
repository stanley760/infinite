package io.adana.infinite.common.web.nacos.enums;

import io.adana.infinite.common.web.domain.consts.CommonConstant;
import io.adana.infinite.common.web.nacos.domain.CustomerNacosConfigProperties.Config;
import io.adana.infinite.common.web.utils.NacosUtils;
import lombok.Getter;

/**
 * @author sakura
 * @
 */

@Getter
public enum EnvironmentEnum {

    /**
     * development
     */
    dev(new ConfigEnv[]{CommonExtConfigEnum.dev, CommonSharedConfigEnum.dev}),

    /**
     * testing
     */
    test(new ConfigEnv[]{CommonExtConfigEnum.test, CommonSharedConfigEnum.test}),

    /**
     * production
     */
    prod(new ConfigEnv[]{CommonExtConfigEnum.prod, CommonSharedConfigEnum.prod}),
    ;

    private final ConfigEnv[] configs;

    EnvironmentEnum(ConfigEnv[] configs) {
        this.configs = configs;
    }

    /**
     * the Enumeration Class about Extend Configurations.
     */
    public enum CommonExtConfigEnum implements ConfigEnv {


        /**
         * the environment of development.
         */
        dev(NacosUtils.create(CommonConstant.COMMON_EXT_CONFIG_NAME, CommonConstant.ENV_DEV)),
        /**
         * the environment of testing.
         */
        test(NacosUtils.create(CommonConstant.COMMON_EXT_CONFIG_NAME, CommonConstant.ENV_TEST)),

        /**
         * the environment of production.
         */
        prod(NacosUtils.create(CommonConstant.COMMON_EXT_CONFIG_NAME, CommonConstant.ENV_PROD)),
        ;

        private final Config extendConfig;

        CommonExtConfigEnum(Config extendConfig) {
            this.extendConfig = extendConfig;
        }

        @Override
        public Config getExtendConfig() {
            return this.extendConfig;
        }

        /**
         * Notice: there is which about some extend Configurations,
         * So we just do new Object of Config and do nothing else.
         *
         * @return {@link Config}
         */
        @Override
        public Config getSharedConfig() {
            return NacosUtils.create();
        }
    }

    /**
     * the Enumeration Class about Shared Configurations.
     */
    public enum CommonSharedConfigEnum implements ConfigEnv {

        /**
         * the environment of development.
         */
        dev(NacosUtils.create(CommonConstant.COMMON_SHARED_CONFIG_NAME, CommonConstant.ENV_DEV)),
        /**
         * the environment of testing.
         */
        test(NacosUtils.create(CommonConstant.COMMON_SHARED_CONFIG_NAME, CommonConstant.ENV_TEST)),

        /**
         * the environment of production.
         */
        prod(NacosUtils.create(CommonConstant.COMMON_SHARED_CONFIG_NAME, CommonConstant.ENV_PROD)),
        ;

        private final Config sharedConfig;

        CommonSharedConfigEnum(Config sharedConfig) {
            this.sharedConfig = sharedConfig;
        }

        @Override
        public Config getExtendConfig() {
            return NacosUtils.create();
        }

        @Override
        public Config getSharedConfig() {
            return this.sharedConfig;
        }
    }
}
