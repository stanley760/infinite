package io.adana.infinite.gateway.config;

import com.alibaba.csp.sentinel.adapter.gateway.sc.callback.BlockRequestHandler;
import com.alibaba.csp.sentinel.adapter.gateway.sc.callback.GatewayCallbackManager;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

/**
 * Sentinel Gateway 初始化配置，注册自定义限流响应处理器
 *
 * @author stanley
 */
@Slf4j
@Configuration
public class GatewaySentinelConfig {

    private final BlockRequestHandler blockRequestHandler;

    public GatewaySentinelConfig(BlockRequestHandler blockRequestHandler) {
        this.blockRequestHandler = blockRequestHandler;
    }

    @PostConstruct
    public void init() {
        GatewayCallbackManager.setBlockHandler(blockRequestHandler);
        log.info(
                "[Sentinel] 自定义 BlockHandler 注册成功: {}",
                blockRequestHandler.getClass().getSimpleName());
    }
}
