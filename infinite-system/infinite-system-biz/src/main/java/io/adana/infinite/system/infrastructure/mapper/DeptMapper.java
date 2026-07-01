package io.adana.infinite.system.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.system.infrastructure.persistence.po.dept.DepartmentEntity;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** 部门 Mapper 接口 */
@Mapper
public interface DeptMapper extends BaseMapper<DepartmentEntity> {

    /**
     * 根据部门ID查询部门名称
     *
     * @param deptId 部门ID
     * @return 部门名称
     */
    @Select("SELECT dept_name FROM infinite.t_dept WHERE id = #{deptId} AND del_flag = 0")
    String selectDeptNameById(@Param("deptId") Long deptId);

    /**
     * 根据部门ID列表批量查询部门
     *
     * @param deptIds 部门ID列表
     * @return 部门实体列表
     */
    @Select(
            "<script>"
                    + "SELECT id, dept_name FROM infinite.t_dept WHERE id IN "
                    + "<foreach item='id' collection='deptIds' open='(' separator=',' close=')'>"
                    + "#{id}"
                    + "</foreach>"
                    + " AND del_flag = 0"
                    + "</script>")
    List<DepartmentEntity> selectDeptNamesByIds(@Param("deptIds") List<Long> deptIds);
}
