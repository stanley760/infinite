package io.adana.infinite.gateway.config;

import jakarta.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;

import com.alibaba.csp.sentinel.adapter.gateway.sc.callback.BlockRequestHandler;
import com.alibaba.csp.sentinel.adapter.gateway.sc.callback.GatewayCallbackManager;

/**
 * @description Sentinel Gateway 初始化配置，注册自定义限流响应处理器
 * @author stanley
 **/
@Configuration
public class GatewaySentinelConfig {

    @Autowired
    private BlockRequestHandler blockRequestHandler;

    @PostConstruct
    public void init() {
        //todo
        GatewayCallbackManager.setBlockHandler(blockRequestHandler);
    }
}
