package io.adana.infinite.system.application.service;

import io.adana.infinite.system.application.command.UserRoleAssignCommandHandler;
import io.adana.infinite.system.dto.command.UserRoleAssignCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * @author stanley
 * @version 1.0
 * @description 用户-角色关系服务
 * @date 2026-06-10 16:28
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserRoleService {

    private final UserRoleAssignCommandHandler userRoleAssignCommandHandler;

    /**
     * 分配角色
     *
     * @param userId     用户ID
     * @param roleIds    角色ID列表
     * @param operatorId 操作者ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void assignRole(Long userId, List<Long> roleIds, Long operatorId) {
        log.info("Assigning roles to user ID: {}", userId);
        UserRoleAssignCommand command = new UserRoleAssignCommand(userId, roleIds, operatorId);
        userRoleAssignCommandHandler.handle(command);
    }
}
