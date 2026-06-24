package io.adana.infinite.system.application.command;

import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.system.application.converter.UserResponseConverter;
import io.adana.infinite.system.domain.exception.UserDomainException;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.Email;
import io.adana.infinite.system.domain.model.valueobject.Phone;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.dto.command.UserUpdateCommand;
import io.adana.infinite.system.dto.enums.GenderEnum;
import io.adana.infinite.system.dto.response.UserResponse;
import java.text.MessageFormat;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户更新命令处理器
 *
 * <p>CQRS命令端 - 处理用户更新命令
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserUpdateCommandHandler {

    private final UserRepository userRepository;
    private final UserResponseConverter userResponseConverter;

    /**
     * 处理用户更新命令
     *
     * @param command 更新用户命令
     * @return 用户响应
     */
    @Transactional(rollbackFor = Exception.class)
    public UserResponse handle(UserUpdateCommand command) {
        log.info("Updating user with command: {}", command);

        // 1. 查找用户
        UserId userId = new UserId(command.getUserId());
        User user =
                userRepository
                        .findById(userId)
                        .orElseThrow(
                                () ->
                                        new ServerException(
                                                MessageFormat.format(
                                                        UserDomainException.USER_NOT_FOUND_ERROR
                                                                .getMsg(),
                                                        command.getUserId()),
                                                UserDomainException.USER_NOT_FOUND_ERROR
                                                        .getCode()));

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
            user.clearRoles();
            user.assignRoles(command.getRoleIds());
        }

        // 5. 保存用户
        User savedUser = userRepository.save(user);

        log.info("User updated successfully with ID: {}", command.getUserId());

        return userResponseConverter.toResponse(savedUser);
    }
}
