package io.adana.infinite.system.interfaces.admin.tenant.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.time.LocalDate;
import lombok.Data;

/**
 * 更新租户请求
 *
 * <p>企业代码创建后不可修改，不在此请求中。
 *
 * @author stanley
 */
@Data
@Schema(description = "更新租户请求")
public class TenantUpdateReqVO implements Serializable {

    @Schema(description = "租户编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "租户编号不能为空")
    private Long id;

    @Schema(description = "租户名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "Acme 公司")
    @NotBlank(message = "租户名称不能为空")
    @Size(max = 30, message = "租户名称长度不能超过30个字符")
    private String name;

    @Schema(description = "联系人", requiredMode = Schema.RequiredMode.REQUIRED, example = "张三")
    @NotBlank(message = "联系人不能为空")
    @Size(max = 30, message = "联系人长度不能超过30个字符")
    private String contactName;

    @Schema(description = "联系手机", example = "13800138000")
    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String contactMobile;

    @Schema(description = "租户套餐编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "租户套餐不能为空")
    private Long packageId;

    @Schema(
            description = "过期时间（日期）",
            requiredMode = Schema.RequiredMode.REQUIRED,
            example = "2030-12-31")
    @NotNull(message = "过期时间不能为空")
    private LocalDate expireTime;

    @Schema(description = "账号数量上限", requiredMode = Schema.RequiredMode.REQUIRED, example = "50")
    @NotNull(message = "账号数量上限不能为空")
    @Positive(message = "账号数量上限必须大于 0")
    private Integer accountCount;

    @Schema(
            description = "注册策略：0-开放注册，1-关闭注册",
            requiredMode = Schema.RequiredMode.REQUIRED,
            example = "1")
    @NotNull(message = "注册策略不能为空")
    private Integer registerType;
}
