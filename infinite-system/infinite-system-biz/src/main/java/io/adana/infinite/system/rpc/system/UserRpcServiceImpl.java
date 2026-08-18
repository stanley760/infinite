package io.adana.infinite.system.rpc.system;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.domain.po.PageResult;
import io.adana.infinite.system.api.user.UserRpcApi;
import io.adana.infinite.system.application.command.user.query.UserQueryHandler;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.dto.query.UserPageQuery;
import io.adana.infinite.system.dto.query.UserSimpleQuery;
import io.adana.infinite.system.dto.response.UserDetailResponse;
import io.adana.infinite.system.dto.response.UserResponse;
import io.adana.infinite.system.dto.response.UserSimpleResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.LoadbalanceRules;
import org.apache.dubbo.config.annotation.DubboService;

/**
 * 用户 RPC 服务实现
 *
 * <p>RPC 接口仅暴露查询操作，符合跨服务调用不应触发命令的设计原则。
 *
 * @author stanley
 */
@Slf4j
@DubboService(
        version = RpcConstant.SYSTEM_VERSION,
        group = RpcConstant.SYSTEM_GROUP,
        timeout = 5000,
        retries = 2,
        loadbalance = LoadbalanceRules.ROUND_ROBIN)
@RequiredArgsConstructor
public class UserRpcServiceImpl implements UserRpcApi {

    private final UserQueryHandler userQueryHandler;
    private final UserRepository userRepository;

    @Override
    public UserDetailResponse getUserDetail(Long userId) {
        log.info("RPC call: getUserDetail, userId={}", userId);
        // TODO: implement UserDetailResponse conversion
        return null;
    }

    @Override
    public UserResponse getUserByUsername(String username) {
        log.info("RPC call: getUserByUsername, username={}", username);
        // TODO: add findByUsername to query handler
        return null;
    }

    @Override
    public UserResponse getUserByEmail(String email) {
        log.info("RPC call: getUserByEmail, email={}", email);
        // TODO: implement when needed
        return null;
    }

    @Override
    public UserResponse getUserByPhone(String phone) {
        log.info("RPC call: getUserByPhone, phone={}", phone);
        // TODO: implement when needed
        return null;
    }

    @Override
    public List<UserResponse> getUsersByIds(List<Long> userIds) {
        log.info("RPC call: getUsersByIds, userIds={}", userIds);
        if (userIds == null || userIds.isEmpty()) {
            return List.of();
        }
        // TODO: add findByIds to query handler
        return List.of();
    }

    @Override
    public PageResult<UserResponse> queryUserPage(UserPageQuery query) {
        log.info("RPC call: queryUserPage");
        return userQueryHandler.findPage(query);
    }

    @Override
    public List<UserSimpleResponse> querySimpleUserList(UserSimpleQuery query) {
        log.info("RPC call: querySimpleUserList");
        // TODO: implement
        return List.of();
    }

    @Override
    public List<UserSimpleResponse> getAllEnabledUsers() {
        log.info("RPC call: getAllEnabledUsers");
        // TODO: implement
        return List.of();
    }

    @Override
    public boolean usernameExists(String username) {
        log.info("RPC call: usernameExists, username={}", username);
        return userRepository.existsByUsername(username);
    }

    @Override
    public boolean emailExists(String email) {
        log.info("RPC call: emailExists, email={}", email);
        // TODO: implement when needed
        return false;
    }

    @Override
    public boolean phoneExists(String phone) {
        log.info("RPC call: phoneExists, phone={}", phone);
        // TODO: implement when needed
        return false;
    }
}
