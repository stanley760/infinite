package io.adana.infinite.system.application.command.oauth2;

import java.io.Serializable;
import lombok.Data;

/**
 * 刷新访问令牌命令
 *
 * @author stanley
 */
@Data
public class AccessTokenRefreshCommand implements Serializable {

    private String refreshToken;
    private String clientId;
}
