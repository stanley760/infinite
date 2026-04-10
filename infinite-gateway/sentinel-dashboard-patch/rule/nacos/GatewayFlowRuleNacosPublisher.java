package com.alibaba.csp.sentinel.dashboard.rule.nacos;

import com.alibaba.csp.sentinel.adapter.gateway.common.rule.GatewayFlowRule;
import com.alibaba.csp.sentinel.dashboard.datasource.entity.gateway.GatewayFlowRuleEntity;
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
 * 将网关流控规则写入 Nacos
 * 供 GatewayFlowRuleController 使用
 * dataId: {appName}-gw-flow-rules  groupId: SENTINEL_GROUP
 */
@Component("gatewayFlowRuleNacosPublisher")
public class GatewayFlowRuleNacosPublisher implements DynamicRulePublisher<List<GatewayFlowRuleEntity>> {

    @Autowired
    private ConfigService configService;

    @Override
    public void publish(String appName, List<GatewayFlowRuleEntity> rules) throws Exception {
        Preconditions.checkNotNull(appName);
        Preconditions.checkNotNull(rules);

        List<GatewayFlowRule> gatewayRules = rules.stream()
                .map(GatewayFlowRuleEntity::toGatewayFlowRule)
                .collect(Collectors.toList());

        configService.publishConfig(
                appName + NacosConfigUtil.GW_FLOW_DATA_ID_POSTFIX,
                NacosConfigUtil.GROUP_ID,
                JSON.toJSONString(gatewayRules),
                ConfigType.JSON.getType()
        );
    }
}
