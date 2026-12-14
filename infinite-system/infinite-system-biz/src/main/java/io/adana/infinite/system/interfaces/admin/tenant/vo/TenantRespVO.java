package io.adana.infinite.system.interfaces.admin.tenant.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 租户管理响应
 *
 * @author stanley
 */
@Data
@Schema(description = "租户管理响应")
public class TenantRespVO implements Serializable {

    @Schema(description = "租户编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    private Long id;

    @Schema(description = "租户名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "Acme 公司")
    private String name;

    @Schema(description = "企业代码", requiredMode = Schema.RequiredMode.REQUIRED, example = "acme")
    private String code;

    @Schema(
            description = "租户状态：0-禁用，1-启用",
            requiredMode = Schema.RequiredMode.REQUIRED,
            example = "1")
    private Integer status;

    @Schema(description = "联系人", example = "张三")
    private String contactName;

    @Schema(description = "联系手机", example = "13800138000")
    private String contactMobile;

    @Schema(description = "租户套餐编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    private Long packageId;

    @Schema(description = "过期时间（日期）", example = "2030-12-31")
    private LocalDate expireTime;

    @Schema(description = "账号数量上限", requiredMode = Schema.RequiredMode.REQUIRED, example = "50")
    private Integer accountCount;

    @Schema(description = "注册策略：0-开放注册，1-关闭注册", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer registerType;

    @Schema(description = "是否系统内置租户；系统内置租户不能删除、停用或更换套餐")
    private Boolean systemTenant;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
