package io.adana.infinite.system.interfaces.admin.tenant.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import lombok.Data;

/**
 * 登录页租户识别响应
 *
 * @author stanley
 */
@Data
@Schema(description = "登录页租户识别响应")
public class TenantResolveRespVO implements Serializable {

    @Schema(
            description = "租户功能是否开启；false 时登录 / 注册无需识别租户",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean tenantEnabled;

    @Schema(description = "识别出的租户；未识别到时为 null")
    private TenantInfo tenant;

    /** 租户在登录页展示所需的最小信息（不含任何用户是否存在的信息） */
    @Data
    @Schema(description = "租户信息")
    public static class TenantInfo implements Serializable {

        @Schema(description = "租户编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
        private Long id;

        @Schema(description = "企业代码", requiredMode = Schema.RequiredMode.REQUIRED, example = "acme")
        private String code;

        @Schema(
                description = "租户名",
                requiredMode = Schema.RequiredMode.REQUIRED,
                example = "Acme 公司")
        private String name;

        @Schema(
                description = "注册策略：0-开放注册，1-关闭注册",
                requiredMode = Schema.RequiredMode.REQUIRED,
                example = "0")
        private Integer registerType;
    }
}
