package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.system.infrastructure.persistence.po.permission.RoleEntity;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** 角色 Mapper 接口 */
@Mapper
public interface RoleMapper extends BaseMapper<RoleEntity> {

    /**
     * 根据角色ID列表批量查询角色
     *
     * @param roleIds 角色ID列表
     * @return 角色实体列表
     */
    @Select(
            "<script>"
                    + "SELECT id, role_name, role_code FROM infinite.t_role WHERE id IN "
                    + "<foreach item='id' collection='roleIds' open='(' separator=',' close=')'>"
                    + "#{id}"
                    + "</foreach>"
                    + " AND del_flag = 0"
                    + "</script>")
    List<RoleEntity> selectRoleNamesByIds(@Param("roleIds") List<Long> roleIds);

    /**
     * 根据角色ID查询角色名称
     *
     * @param roleId 角色ID
     * @return 角色名称
     */
    @Select("SELECT role_name FROM infinite.t_role WHERE id = #{roleId} AND del_flag = 0")
    String selectRoleNameById(@Param("roleId") Long roleId);
}
