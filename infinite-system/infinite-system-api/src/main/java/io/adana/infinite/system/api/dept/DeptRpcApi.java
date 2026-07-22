package io.adana.infinite.system.api.dept;

import io.adana.infinite.system.dto.response.DeptResponse;
import io.adana.infinite.system.dto.response.DeptSimpleResponse;
import java.util.Collection;
import java.util.List;

/**
 * 部门 RPC 服务接口
 *
 * <p>基于 infinite-spring-boot-starter-rpc 实现，使用 Dubbo + Feign 混合调用方式
 *
 * <p>RPC 接口仅暴露查询操作和校验操作，符合跨服务调用不应触发命令的设计原则。
 *
 * @author infinite
 * @since 1.0.0
 */
public interface DeptRpcApi {

    /**
     * 根据部门ID查询部门
     *
     * @param deptId 部门ID
     * @return 部门响应
     */
    DeptResponse getDeptById(Long deptId);

    /**
     * 根据部门ID集合查询部门列表
     *
     * @param deptIds 部门ID集合
     * @return 部门响应列表
     */
    List<DeptResponse> getDeptListByIds(Collection<Long> deptIds);

    /**
     * 获取所有启用部门的精简列表
     *
     * @return 部门精简响应列表
     */
    List<DeptSimpleResponse> getSimpleDeptList();

    /**
     * 获取指定部门的所有子部门
     *
     * @param deptId 部门ID
     * @return 子部门响应列表
     */
    List<DeptResponse> getChildDeptList(Long deptId);

    /**
     * 校验部门集合是否合法（存在且启用）
     *
     * @param deptIds 部门ID集合
     * @return true-合法 false-不合法
     */
    boolean validateDeptList(Collection<Long> deptIds);
}
