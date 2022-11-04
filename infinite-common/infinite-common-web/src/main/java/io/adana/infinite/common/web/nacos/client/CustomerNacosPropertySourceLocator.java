/*
 * Copyright 2013-2018 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.adana.infinite.common.web.nacos.client;

import com.alibaba.cloud.nacos.NacosConfigManager;
import com.alibaba.cloud.nacos.NacosConfigProperties;
import io.adana.infinite.common.web.domain.consts.CommonConstant;
import io.adana.infinite.common.web.domain.consts.NacosConstant;
import io.adana.infinite.common.web.domain.consts.SymbolConstant;
import io.adana.infinite.common.web.nacos.domain.CustomerNacosConfigProperties;
import io.adana.infinite.common.web.nacos.service.CustomerNacosConfigService;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.CompositePropertySource;
import org.springframework.core.env.Environment;
import org.springframework.core.env.PropertySource;

/**
 * @author xiaojing
 * @author pbting
 */
@Order(0)
public class CustomerNacosPropertySourceLocator extends AbstractNacosPropertySourceLocator {

	private static final Logger log = LoggerFactory
			.getLogger(CustomerNacosPropertySourceLocator.class);

	public CustomerNacosPropertySourceLocator(CustomerNacosConfigProperties customerNacosConfigProperties, NacosConfigManager nacosConfigManager) {
		super(customerNacosConfigProperties, nacosConfigManager);
	}

	public CustomerNacosPropertySourceLocator(CustomerNacosConfigProperties customerNacosConfigProperties, NacosConfigProperties nacosConfigProperties) {
		super(customerNacosConfigProperties, nacosConfigProperties);
	}

	@Override
	public PropertySource<?> locate(Environment env) {
		CompositePropertySource composite = (CompositePropertySource)super.locate(env);
		CustomerNacosConfigService configService = this.customerNacosConfigProperties.configServiceInstance();

		if (null == configService) {
			log.error("no instance of config service found, can't load config from nacos");
			return null;
		} else {
			this.nacosPropertySourceBuilder = new CustomerNacosPropertySourceBuilder(configService, this.customerNacosConfigProperties.getTimeout());
			// load shared configuration.
			this.loadSharedConfigurationCopy(composite);
			// load extension configuration.
			this.loadExtConfigurationCopy(composite);
			return composite;
		}
	}


}
