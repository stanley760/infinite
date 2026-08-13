package io.adana.infinite.system.application.command.oauth2;

import java.io.Serializable;
import java.util.List;
import lombok.Data;

/**
 * 创建访问令牌命令
 *
 * @author stanley
 */
@Data
public class AccessTokenCreateCommand implements Serializable {

    private Long userId;
    private Integer userType;
    private String clientId;
    private List<String> scopes;
}
