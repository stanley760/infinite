package io.adana.infinite.system.rpc.system;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.system.api.role.RoleRpcApi;
import io.adana.infinite.system.application.command.role.query.RoleQueryHandler;
import io.adana.infinite.system.domain.repository.RoleRepository;
import io.adana.infinite.system.dto.response.RoleResponse;
import io.adana.infinite.system.dto.response.RoleSimpleResponse;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.LoadbalanceRules;
import org.apache.dubbo.config.annotation.DubboService;

/**
 * 角色 RPC 服务实现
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
public class RoleRpcServiceImpl implements RoleRpcApi {

    private final RoleQueryHandler roleQueryHandler;
    private final RoleRepository roleRepository;

    @Override
    public RoleResponse getRoleById(Long roleId) {
        log.info("RPC call: getRoleById, roleId={}", roleId);
        return roleQueryHandler.findById(roleId);
    }

    @Override
    public List<RoleResponse> getRoleListByIds(Collection<Long> roleIds) {
        log.info("RPC call: getRoleListByIds, roleIds={}", roleIds);
        if (roleIds == null || roleIds.isEmpty()) {
            return List.of();
        }
        return roleQueryHandler.findByIds(roleIds);
    }

    @Override
    public List<RoleSimpleResponse> getSimpleRoleList() {
        log.info("RPC call: getSimpleRoleList");
        return roleQueryHandler.findSimpleList();
    }

    @Override
    public boolean validRoleList(Collection<Long> roleIds) {
        log.info("RPC call: validRoleList, roleIds={}", roleIds);
        if (roleIds == null || roleIds.isEmpty()) {
            return true;
        }
        for (Long roleId : roleIds) {
            var role =
                    roleRepository.findById(
                            new io.adana.infinite.system.domain.model.valueobject.RoleId(roleId));
            if (role.isEmpty() || !role.get().isEnabled()) {
                return false;
            }
        }
        return true;
    }
}
