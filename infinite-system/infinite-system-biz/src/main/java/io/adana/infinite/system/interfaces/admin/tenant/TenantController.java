package io.adana.infinite.system.interfaces.admin.tenant;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.web.annotation.TenantIgnore;
import io.adana.infinite.system.application.command.tenant.query.TenantQueryHandler;
import io.adana.infinite.system.infrastructure.persistence.tenant.TenantEntity;
import io.adana.infinite.system.interfaces.admin.tenant.vo.TenantResolveRespVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.PermitAll;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 租户识别控制器
 *
 * <p>登录 / 注册之前，前端调用本接口确定当前操作的是哪个租户：域名优先，企业代码兜底。 识别结果只包含租户的展示信息，用于渲染「正在登录：某企业」与可用的注册入口。
 *
 * <p>接口免登录且忽略租户（此时尚未确定租户）；租户停用 / 到期时返回对应错误码，前端据此展示专用提示页。
 *
 * @author stanley
 */
@RestController
@RequestMapping("/system/tenant")
@RequiredArgsConstructor
@Tag(name = "租户识别", description = "登录页识别租户")
public class TenantController {

    private final TenantQueryHandler tenantQueryHandler;

    @GetMapping("/resolve")
    @PermitAll
    @TenantIgnore
    @Operation(summary = "识别租户（域名优先，企业代码兜底）")
    public BaseResponse<TenantResolveRespVO> resolve(
            @Parameter(description = "企业代码", example = "acme")
                    @RequestParam(value = "code", required = false)
                    String code,
            @Parameter(description = "访问域名", example = "acme.app.example.com")
                    @RequestParam(value = "domain", required = false)
                    String domain,
            HttpServletResponse response) {
        // 识别结果随参数变化，禁止中间缓存串用
        response.setHeader("Cache-Control", "no-store");

        TenantResolveRespVO respVO = new TenantResolveRespVO();
        respVO.setTenantEnabled(tenantQueryHandler.isTenantEnabled());
        if (Boolean.TRUE.equals(respVO.getTenantEnabled()) && (code != null || domain != null)) {
            TenantEntity tenant = tenantQueryHandler.resolveForLogin(code, domain);
            TenantResolveRespVO.TenantInfo info = new TenantResolveRespVO.TenantInfo();
            info.setId(tenant.getId());
            info.setCode(tenant.getCode());
            info.setName(tenant.getName());
            info.setRegisterType(tenant.getRegisterType());
            respVO.setTenant(info);
        }
        return BaseResponse.success(respVO);
    }
}
