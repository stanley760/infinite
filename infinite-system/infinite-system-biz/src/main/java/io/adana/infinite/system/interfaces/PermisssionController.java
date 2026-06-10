package io.adana.infinite.system.interfaces;

import io.adana.infinite.system.application.service.UserRoleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @author stanley
 * @description:
 * @date 2026-06-10 16:11
 * @version 1.0
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@Tag(name = "管理后台 - 权限")
@RequestMapping("/system/permission")
public class PermisssionController {

    private final UserRoleService userRoleService;
    // ==================== 角色管理 ====================
    /**
     * 分配角色
     */
    @PutMapping("/{userId}/roles")
    @Operation(summary = "分配角色")
    public void assignRole(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @RequestBody List<Long> roleIds) {
        log.info("REST request to assign roles to user: {}", userId);
        userRoleService.assignRole(userId, roleIds, null);
    }
}
