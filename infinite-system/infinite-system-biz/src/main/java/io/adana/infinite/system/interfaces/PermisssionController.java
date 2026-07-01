package io.adana.infinite.system.interfaces;

import io.adana.infinite.system.application.command.UserRoleAssignCommand;
import io.adana.infinite.system.application.command.permission.UserRoleAssignCommandHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 权限管理控制器
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@Tag(name = "管理后台 - 权限")
@RequestMapping("/system/permission")
public class PermisssionController {

    private final UserRoleAssignCommandHandler userRoleAssignCommandHandler;

    // ==================== 角色管理 ====================

    /** 分配角色 */
    @PutMapping("/{userId}/roles")
    @Operation(summary = "分配角色")
    public void assignRole(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @RequestBody List<Long> roleIds) {
        UserRoleAssignCommand command = new UserRoleAssignCommand(userId, roleIds, null);
        userRoleAssignCommandHandler.handle(command);
    }
}
