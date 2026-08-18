package io.adana.infinite.system.interfaces.admin.user;

import io.adana.infinite.framework.common.domain.po.PageResult;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.system.application.command.user.query.UserQueryHandler;
import io.adana.infinite.system.dto.query.UserPageQuery;
import io.adana.infinite.system.dto.response.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 用户查询控制器
 *
 * <p>直接注入查询处理器
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequestMapping("/system/users/query")
@RequiredArgsConstructor
@Tag(name = "用户查询", description = "用户查询相关接口")
public class UserQueryController {

    private final UserQueryHandler userQueryHandler;

    @PostMapping("/page")
    @Operation(summary = "分页查询用户")
    @PreAuthorize("@ss.hasPermission('system::user:query')")
    public BaseResponse<PageResult<UserResponse>> queryUserPage(@RequestBody UserPageQuery query) {
        return BaseResponse.success(userQueryHandler.findPage(query));
    }

    @GetMapping("/{userId}")
    @Operation(summary = "查询用户详情")
    @PreAuthorize("@ss.hasPermission('system::user:query')")
    public BaseResponse<UserResponse> queryUserDetail(
            @Parameter(description = "用户ID") @PathVariable Long userId) {
        return BaseResponse.success(userQueryHandler.findById(userId));
    }
}
