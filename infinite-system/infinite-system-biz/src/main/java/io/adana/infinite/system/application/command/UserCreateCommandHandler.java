package io.adana.infinite.system.application.command;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.id.api.DistributedIdApi;
import io.adana.infinite.system.application.converter.UserResponseConverter;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.Email;
import io.adana.infinite.system.domain.model.valueobject.Phone;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.model.valueobject.Username;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.domain.service.UserDomainService;
import io.adana.infinite.system.dto.command.UserCreateCommand;
import io.adana.infinite.system.dto.enums.GenderEnum;
import io.adana.infinite.system.dto.response.UserResponse;
import io.vavr.control.Try;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户创建命令处理器
 *
 * <p>CQRS命令端 - 处理用户创建命令
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserCreateCommandHandler {

    private final UserDomainService userDomainService;
    private final UserRepository userRepository;
    private final DistributedIdApi distributedIdApi;
    private final UserResponseConverter userResponseConverter;

    /**
     * 处理用户创建命令
     *
     * @param command 创建用户命令
     * @return 用户响应
     */
    @Transactional(rollbackFor = Exception.class)
    public UserResponse handle(UserCreateCommand command) {
        log.info("Creating user with command: {}", command);

        // 1. 生成用户ID
        Long userId = generateUserId();
        UserId userIdObj = new UserId(userId);
        String userNo = generateUserNo();
        // 2. 创建用户聚合根
        Username username = new Username(command.getUsername());
        User user =
                userDomainService.createUser(
                        userIdObj,
                        userNo,
                        username,
                        command.getPassword(),
                        command.getNickName(),
                        command.getOperatorId(),
                        command.getOperatorName());

        assembleUserInfoValues(command, user);

        // 6. 保存用户聚合根
        User savedUser = userRepository.save(user);

        // 7. 领域事件会在事务提交后自动发布

        log.info("User created successfully with ID: {}", userId);

        return userResponseConverter.toResponse(savedUser);
    }

    private void assembleUserInfoValues(UserCreateCommand command, User user) {
        // 3. 设置额外信息
        if (command.getGender() != null
                || command.getEmail() != null
                || command.getPhone() != null
                || command.getDetailAddress() != null) {
            user.updateBasicInfo(
                    command.getNickName(),
                    GenderEnum.fromCode(
                            command.getGender() != null ? command.getGender().getCode() : 2),
                    new Email(command.getEmail()),
                    new Phone(command.getPhone()),
                    command.getDetailAddress(),
                    command.getOperatorId());
        }

        // 4. 设置部门
        if (command.getDeptId() != null) {
            user.setDepartment(command.getDeptId(), true);
        }

        // 5. 分配角色
        if (command.getRoleIds() != null && !command.getRoleIds().isEmpty()) {
            user.assignRoles(command.getRoleIds());
        }
    }

    /** 生成用户ID */
    private Long generateUserId() {
        return Try.of(() -> distributedIdApi.getNextId("system_user_id"))
                .map(response -> Long.valueOf(response.getData()))
                .onFailure(e -> log.error("Failed to generate distributed ID for user", e))
                .getOrElseThrow(e -> new ServerException("生成分布式id服务发生异常错误", e));
    }

    /** 生成用户编号 */
    private String generateUserNo() {
        return Try.of(() -> distributedIdApi.getNextId("N", "system_user_no"))
                .map(BaseResponse::getData)
                .onFailure(e -> log.error("Failed to generate distributed ID for userNo", e))
                .getOrElseThrow(e -> new ServerException("生成分布式用户编号服务发生异常错误", e));
    }
}
