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
 * 创建租户请求
 *
 * <p>创建租户的同时，会在新租户下创建一个租户管理员账号（拥有套餐内的全部菜单）。
 *
 * @author stanley
 */
@Data
@Schema(description = "创建租户请求")
public class TenantCreateReqVO implements Serializable {

    @Schema(
            description = "企业代码（登录页识别租户用，创建后不可修改）",
            requiredMode = Schema.RequiredMode.REQUIRED,
            example = "acme")
    @NotBlank(message = "企业代码不能为空")
    @Pattern(
            regexp = "^[a-z0-9][a-z0-9-]{0,30}[a-z0-9]$",
            message = "企业代码须为 2-32 位小写字母、数字或中划线，且以字母或数字开头结尾")
    private String code;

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

    @Schema(description = "过期时间（日期）", example = "2030-12-31")
    private LocalDate expireTime;

    @Schema(description = "账号数量上限", requiredMode = Schema.RequiredMode.REQUIRED, example = "50")
    @NotNull(message = "账号数量上限不能为空")
    @Positive(message = "账号数量上限必须大于 0")
    private Integer accountCount;

    @Schema(description = "注册策略：0-开放注册，1-关闭注册；不传默认关闭注册", example = "1")
    private Integer registerType;

    // ========== 租户管理员账号 ==========

    @Schema(
            description = "租户管理员登录账号",
            requiredMode = Schema.RequiredMode.REQUIRED,
            example = "admin")
    @NotBlank(message = "管理员账号不能为空")
    @Size(min = 4, max = 30, message = "管理员账号长度为4-30个字符")
    private String adminUsername;

    @Schema(description = "租户管理员密码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "管理员密码不能为空")
    @Size(min = 6, max = 30, message = "管理员密码长度为6-30个字符")
    private String adminPassword;

    @Schema(description = "租户管理员昵称（可选，默认与管理员账号相同）", example = "企业管理员")
    @Size(max = 30, message = "管理员昵称长度不能超过30个字符")
    private String adminNickname;
}
