package com.alibaba.csp.sentinel.dashboard.rule.nacos;

import com.alibaba.csp.sentinel.adapter.gateway.common.api.ApiDefinition;
import com.alibaba.csp.sentinel.dashboard.datasource.entity.gateway.ApiDefinitionEntity;
import com.alibaba.csp.sentinel.dashboard.rule.DynamicRulePublisher;
import com.alibaba.fastjson.JSON;
import com.alibaba.nacos.api.config.ConfigService;
import com.alibaba.nacos.api.config.ConfigType;
import com.google.common.base.Preconditions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 将网关 API 分组规则写入 Nacos
 * 供 GatewayApiController 使用
 * dataId: {appName}-gw-api-rules  groupId: SENTINEL_GROUP
 */
@Component("gatewayApiRuleNacosPublisher")
public class GatewayApiRuleNacosPublisher implements DynamicRulePublisher<List<ApiDefinitionEntity>> {

    @Autowired
    private ConfigService configService;

    @Override
    public void publish(String appName, List<ApiDefinitionEntity> rules) throws Exception {
        Preconditions.checkNotNull(appName);
        Preconditions.checkNotNull(rules);

        List<ApiDefinition> apiDefinitions = rules.stream()
                .map(ApiDefinitionEntity::toApiDefinition)
                .collect(Collectors.toList());

        configService.publishConfig(
                appName + NacosConfigUtil.GW_API_DATA_ID_POSTFIX,
                NacosConfigUtil.GROUP_ID,
                JSON.toJSONString(apiDefinitions),
                ConfigType.JSON.getType()
        );
    }
}
