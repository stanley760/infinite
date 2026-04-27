package io.adana.infinite.gateway.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;


@Data
@Component
@ConfigurationProperties(prefix = "gateway.route")
@Validated
public class RouteProperties {

    @NotBlank
    private String nacosDataId = "gateway-routes";

    private String nacosGroup = "DEFAULT_GROUP";

    private long timeout = 5000;

    private boolean enableCache = true;

    private int maxRoutes = 1000;

    private boolean enableValidation = true;
}
