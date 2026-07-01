package io.adana.infinite.system.application.command.user;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.id.api.DistributedIdApi;
import io.adana.infinite.system.application.converter.UserResponseConverter;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.Email;
import io.adana.infinite.system.domain.model.valueobject.Phone;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.model.valueobject.Username;
import io.adana.infinite.system.domain.repository.user.UserRepository;
import io.adana.infinite.system.domain.service.UserDomainService;
import io.adana.infinite.system.application.command.UserCreateCommand;
import io.adana.infinite.system.application.command.UserDeleteCommand;
import io.adana.infinite.system.application.command.UserUpdateCommand;
import io.adana.infinite.system.dto.enums.GenderEnum;
import io.adana.infinite.system.dto.response.UserResponse;
import io.vavr.control.Try;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * CQRS 命令端 — 用户创建/更新/删除
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserCommandHandler {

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
    public UserResponse handleCreate(UserCreateCommand command) {
        log.info("[handleCreate 传入参数:{}] ", command);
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

        // 3. 保存用户聚合根（领域事件会在事务提交后自动发布）
        User savedUser = userRepository.save(user);
        log.info("[handleCreate 处理成功:{}] ", user.getUserId());
        return userResponseConverter.toResponse(savedUser);
    }

    /**
     * 处理用户更新命令
     *
     * @param command 更新用户命令
     * @return 用户响应
     */
    public UserResponse handleUpdate(UserUpdateCommand command) {
        // 1. 查找用户
        User user = userRepository.findOrThrow(new UserId(command.getUserId()));

        // 2. 更新基本信息
        user.updateBasicInfo(
                command.getNickName(),
                GenderEnum.fromCode(
                        command.getGender() != null
                                ? command.getGender().getCode()
                                : user.getGender().getCode()),
                new Email(command.getEmail()),
                new Phone(command.getPhone()),
                command.getDetailAddress(),
                command.getOperatorId());

        // 3. 更新部门
        if (command.getDeptId() != null) {
            user.setDepartment(command.getDeptId(), true);
        }

        // 4. 更新角色
        if (command.getRoleIds() != null) {
//            user.clearRoles();
//            user.assignRoles(command.getRoleIds());
        }

        // 5. 保存用户
        User savedUser = userRepository.save(user);

        return userResponseConverter.toResponse(savedUser);
    }

    /**
     * 处理用户删除命令
     *
     * @param command 删除用户命令
     */
    public void handleDelete(UserDeleteCommand command) {
        if (command.getUserIds() != null && !command.getUserIds().isEmpty()) {
            // 批量删除
            handleBatchDelete(command);
        } else {
            // 单个删除
            handleSingleDelete(command);
        }
    }

    private void assembleUserInfoValues(UserCreateCommand command, User user) {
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

        if (command.getDeptId() != null) {
            user.setDepartment(command.getDeptId(), true);
        }
// todo
//        if (command.getRoleIds() != null && !command.getRoleIds().isEmpty()) {
//            user.assignRoles(command.getRoleIds());
//        }
    }

    /** 生成用户ID */
    private Long generateUserId() {
        return Try.of(() -> distributedIdApi.getNextId("system_user_id"))
                .map(response -> Long.valueOf(response.getData()))
                .getOrElseThrow(e -> new ServerException("生成分布式id服务发生异常错误", e));
    }

    /** 生成用户编号 */
    private String generateUserNo() {
        return Try.of(() -> distributedIdApi.getNextId("N", "system_user_no"))
                .map(BaseResponse::getData)
                .getOrElseThrow(e -> new ServerException("生成分布式用户编号服务发生异常错误", e));
    }

    /** 处理单个用户删除 */
    private void handleSingleDelete(UserDeleteCommand command) {
        User user = userRepository.findOrThrow(new UserId(command.getUserId()));
        user.delete(command.getOperatorId(), command.getOperatorName());
        userRepository.save(user);
    }

    /** 处理批量用户删除 */
    private void handleBatchDelete(UserDeleteCommand command) {
        for (Long userId : command.getUserIds()) {
            UserId uid = new UserId(userId);
            userRepository.findById(uid).ifPresent(user -> {
                user.delete(command.getOperatorId(), command.getOperatorName());
                userRepository.save(user);
            });
        }
    }
}
