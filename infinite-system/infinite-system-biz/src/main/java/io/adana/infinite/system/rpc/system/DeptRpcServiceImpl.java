package io.adana.infinite.system.rpc.system;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.system.api.dept.DeptRpcApi;
import io.adana.infinite.system.application.command.dept.query.DeptQueryHandler;
import io.adana.infinite.system.domain.repository.DeptRepository;
import io.adana.infinite.system.dto.response.DeptResponse;
import io.adana.infinite.system.dto.response.DeptSimpleResponse;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.LoadbalanceRules;
import org.apache.dubbo.config.annotation.DubboService;

/**
 * 部门 RPC 服务实现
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
public class DeptRpcServiceImpl implements DeptRpcApi {

    private final DeptQueryHandler deptQueryHandler;
    private final DeptRepository deptRepository;

    @Override
    public DeptResponse getDeptById(Long deptId) {
        log.info("RPC call: getDeptById, deptId={}", deptId);
        return deptQueryHandler.findById(deptId);
    }

    @Override
    public List<DeptResponse> getDeptListByIds(Collection<Long> deptIds) {
        log.info("RPC call: getDeptListByIds, deptIds={}", deptIds);
        if (deptIds == null || deptIds.isEmpty()) {
            return List.of();
        }
        return deptRepository.findByIds(List.copyOf(deptIds)).stream()
                .map(
                        dept ->
                                DeptResponse.builder()
                                        .id(dept.getDeptId().getValue())
                                        .name(dept.getName())
                                        .parentId(dept.getParentId())
                                        .sort(dept.getSort())
                                        .leaderUserId(dept.getLeaderUserId())
                                        .phone(dept.getPhone())
                                        .email(dept.getEmail())
                                        .status(dept.getStatus())
                                        .build())
                .toList();
    }

    @Override
    public List<DeptSimpleResponse> getSimpleDeptList() {
        log.info("RPC call: getSimpleDeptList");
        return deptQueryHandler.findSimpleList();
    }

    @Override
    public List<DeptResponse> getChildDeptList(Long deptId) {
        log.info("RPC call: getChildDeptList, deptId={}", deptId);
        return deptQueryHandler.findChildDepts(deptId);
    }

    @Override
    public boolean validateDeptList(Collection<Long> deptIds) {
        log.info("RPC call: validateDeptList, deptIds={}", deptIds);
        if (deptIds == null || deptIds.isEmpty()) {
            return true;
        }
        for (Long deptId : deptIds) {
            var dept =
                    deptRepository.findById(
                            new io.adana.infinite.system.domain.model.valueobject.DeptId(deptId));
            if (dept.isEmpty() || !dept.get().isEnabled()) {
                return false;
            }
        }
        return true;
    }
}
