package io.adana.infinite.common.center.nacos.client;

import com.alibaba.nacos.api.exception.NacosException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.adana.infinite.common.center.nacos.enums.ConfigFilePatternEnum;
import io.adana.infinite.common.center.nacos.repository.CustomerNacosPropertySourceRepository;
import io.adana.infinite.common.center.nacos.service.CustomerNacosConfigService;
import io.adana.infinite.common.center.nacos.util.DocumentUtil;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.logging.log4j.util.Strings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.config.YamlMapFactoryBean;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.w3c.dom.Document;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.IOException;
import java.io.StringReader;
import java.util.*;

/**
 * @author xiaojing
 * @author pbting
 */
@SuppressWarnings("unchecked")
public class CustomerNacosPropertySourceBuilder {

    private static final Logger log = LoggerFactory.getLogger(CustomerNacosPropertySourceBuilder.class);

    private static final Map<String, Object> EMPTY_MAP = new LinkedHashMap<>();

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
     * @param group  Nacos group
     */
    CustomerNacosPropertySource build(String dataId, String group, String namespace, String fileExtension, boolean isRefreshable) {
        Map<String, Object> p = loadNacosData(dataId, group, namespace, fileExtension);
        CustomerNacosPropertySource nacosPropertySource = new CustomerNacosPropertySource(group, dataId, p, new Date(), isRefreshable);
        CustomerNacosPropertySourceRepository.collectNacosPropertySource(nacosPropertySource);
        return nacosPropertySource;
    }

    /**
     * loading some configurations of the nacos.
     * @param dataId the property of dataId.
     * @param group the property of group.
     * @param namespace the property of namespace.
     * @param fileExtension the property of file extension.
     * @return {@link java.util.Map}
     */
    private Map<String, Object> loadNacosData(String dataId, String group, String namespace, String fileExtension) {
        String data = null;

        try {
            data = configService.getConfig(dataId, group, namespace, timeout);
            Map<String, Object> dataMap = new LinkedHashMap<>(32);
            if (!StringUtils.isEmpty(data)) {
                log.info("Loading nacos data, dataId: {}, group: {}, namespace:{}", dataId, group, namespace);
                // the file pattern of properties.
                if (ConfigFilePatternEnum.PROPERTIES.getVal().equalsIgnoreCase(fileExtension)) {
                    Properties properties = new Properties();
                    properties.load(new StringReader(data));
                    dataMap = DocumentUtil.propertiesToMap(properties);
                }
                // the file pattern of yaml.
                if (ConfigFilePatternEnum.YAML.getVal().equalsIgnoreCase(fileExtension) || ConfigFilePatternEnum.YML.getVal().equalsIgnoreCase(fileExtension)) {
                    YamlMapFactoryBean yamlFactory = new YamlMapFactoryBean();
                    yamlFactory.setResources(new ByteArrayResource(data.getBytes()));
                    DocumentUtil.flattenedMap(dataMap, Objects.requireNonNull(yamlFactory.getObject()), Strings.EMPTY);
                }
                // the file pattern of json
                if (ConfigFilePatternEnum.JSON.getVal().equalsIgnoreCase(fileExtension)) {
                    ObjectMapper mapper = new ObjectMapper();
                    Map<String, Object> nacosDataMap = mapper.readValue(data, LinkedHashMap.class);

                    if (!CollectionUtils.isEmpty(nacosDataMap)) {
                        DocumentUtil.flattenedMap(dataMap, nacosDataMap, Strings.EMPTY);
                    }
                }
                // the file pattern of xml.
                if (ConfigFilePatternEnum.XML.getVal().equalsIgnoreCase(fileExtension)) {
                    dataMap = parseXmlToMap(data);
                }
            } else {
                log.warn("no instance nacos data, dataId: {}, group: {}, namespace:{}", dataId, group, namespace);
            }
            return dataMap.isEmpty() ? EMPTY_MAP : dataMap;
        } catch (NacosException e) {
            log.error("get data from Nacos error,dataId:{}, ", dataId, e);
        } catch (Exception e) {
            log.error("parse data from Nacos error,dataId:{},data:{},", dataId, data, e);
        }
        return EMPTY_MAP;
    }

    /**
     * the parser which change the struct of xml to the struct of map.
     *
     * @param data  the parameter.
     * @return  {@link java.util.Map}
     * @throws IOException the process of parsing xml occur some exceptions.
     */
    private Map<String, Object> parseXmlToMap(String data) throws IOException {
        ObjectUtils.requireNonEmpty(data, "the data must not be null or empty.");
        data = data.replaceAll("\\r", "").replaceAll("\\n", "").replaceAll("\\t", "");
        Map<String, Object> dataMap = new HashMap<>(32);
        try {
            DocumentBuilder documentBuilder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
            Document document = documentBuilder.parse(new InputSource(new StringReader(data)));
            DocumentUtil.parseNodeList(document.getChildNodes(), dataMap, Strings.EMPTY);
        } catch (Exception e) {
            throw new IOException("The xml content parse error.", e.getCause());
        }
        return dataMap;
    }


}
