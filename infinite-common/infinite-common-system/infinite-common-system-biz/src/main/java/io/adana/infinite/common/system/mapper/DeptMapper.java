package io.adana.infinite.common.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.adana.infinite.common.system.domain.param.DeptPageParam;
import io.adana.infinite.common.system.domain.po.DepartmentEntity;
import io.adana.infinite.common.system.domain.vo.DeptVO;
import org.apache.ibatis.annotations.Param;

/**
 * @author sakura
 * @description: 部门数据操作层调用接口
 * @datetime 2022-12-06 17:04
 * @version: 1.0
 */
public interface DeptMapper extends BaseMapper<DepartmentEntity> {

    IPage<DeptVO> getDeptPageByCondition(IPage<?> page, @Param("params") DeptPageParam params);
}
