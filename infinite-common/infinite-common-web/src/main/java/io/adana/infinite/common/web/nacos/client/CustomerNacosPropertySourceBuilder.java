
package io.adana.infinite.common.web.nacos.client;

import com.alibaba.cloud.nacos.parser.NacosDataParserHandler;
import com.alibaba.nacos.api.exception.NacosException;
import io.adana.infinite.common.web.nacos.repository.CustomerNacosPropertySourceRepository;
import io.adana.infinite.common.web.nacos.service.CustomerNacosConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.StringUtils;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * @author xiaojing
 * @author pbting
 */
public class CustomerNacosPropertySourceBuilder {

	private static final Logger log = LoggerFactory
			.getLogger(CustomerNacosPropertySourceBuilder.class);

	private static final Map<String, Object> EMPTY_MAP = new LinkedHashMap();

	private CustomerNacosConfigService configService;

	private long timeout;

	public CustomerNacosPropertySourceBuilder(CustomerNacosConfigService configService, long timeout) {
		this.configService = configService;
		this.timeout = timeout;
	}

	public long getTimeout() {
		return timeout;
	}

	public void setTimeout(long timeout) {
		this.timeout = timeout;
	}

	public CustomerNacosConfigService getConfigService() {
		return configService;
	}

	public void setConfigService(CustomerNacosConfigService configService) {
		this.configService = configService;
	}

	/**
	 * @param dataId Nacos dataId
	 * @param group Nacos group
	 */
	CustomerNacosPropertySource build(String dataId, String group,String namespace, String fileExtension,
									  boolean isRefreshable) {
		Map<String, Object> p = loadNacosData(dataId, group, namespace, fileExtension);
		CustomerNacosPropertySource nacosPropertySource = new CustomerNacosPropertySource(group, dataId,
				p, new Date(), isRefreshable);
		CustomerNacosPropertySourceRepository.collectNacosPropertySource(nacosPropertySource);
		return nacosPropertySource;
	}

	private Map<String, Object> loadNacosData(String dataId, String group, String namespace,
			String fileExtension) {
		String data = null;

		// TODO 这里存在一些问题，需要修改
		try {
			data = configService.getConfig(dataId, group,namespace, timeout);
			if (StringUtils.isEmpty(data)) {
				log.warn(
						"Ignore the empty nacos configuration and get it based on dataId[{}] & group[{}]",
						dataId, group);
				return EMPTY_MAP;
			}
			if (log.isDebugEnabled()) {
				log.debug(String.format(
						"Loading nacos data, dataId: '%s', group: '%s', data: %s", dataId,
						group, data));
			}
			Map<String, Object> dataMap = NacosDataParserHandler.getInstance()
					.parseNacosData(data, fileExtension);
			return dataMap == null ? EMPTY_MAP : dataMap;
		}
		catch (NacosException e) {
			log.error("get data from Nacos error,dataId:{}, ", dataId, e);
		}
		catch (Exception e) {
			log.error("parse data from Nacos error,dataId:{},data:{},", dataId, data, e);
		}
		return EMPTY_MAP;
	}

}
