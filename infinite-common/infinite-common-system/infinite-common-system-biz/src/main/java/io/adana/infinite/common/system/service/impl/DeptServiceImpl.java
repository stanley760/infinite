package io.adana.infinite.common.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.adana.infinite.common.system.api.IDeptApi;
import io.adana.infinite.common.system.domain.constant.UserConstant;
import io.adana.infinite.common.system.domain.po.DepartmentEntity;
import io.adana.infinite.common.system.domain.vo.DeptVO;
import io.adana.infinite.common.system.exception.UserException;
import io.adana.infinite.common.system.mapper.DeptMapper;
import io.adana.infinite.common.system.param.DeptPageParam;
import io.adana.infinite.common.system.param.DeptParam;
import io.adana.infinite.common.system.service.IDeptService;
import io.adana.infinite.common.web.exception.Asserts;
import io.adana.infinite.common.web.utils.bean.BeanCopyConverUtil;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.apache.dubbo.config.annotation.Service;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * @author sakura
 * @description: 部门相关业务层
 * @datetime 2022-12-06 17:02
 * @version: 1.0
 */
@Service(version = UserConstant.SERVICE_VERSION, group = UserConstant.SERVICE_GROUP)
@RequiredArgsConstructor
public class DeptServiceImpl extends ServiceImpl<DeptMapper, DepartmentEntity> implements IDeptService, IDeptApi {

    private final DeptMapper deptMapper;

    @Override
    public List<DeptVO> getDeptsByCondition(DeptParam params) {
        LambdaQueryWrapper<DepartmentEntity> queryWrapper = getDeptLambdaQueryWrapper(params);
        List<DepartmentEntity> deptList = deptMapper.selectList(queryWrapper);

        if (CollectionUtils.isEmpty(deptList)) {
            return new ArrayList<>();
        }
        return BeanCopyConverUtil.convertListTo(deptList, DeptVO::new);
    }

    @Override
    public IPage<DeptVO> getDeptPageByCondition(DeptPageParam params) {
        IPage<?> page = new Page<>(params.getPage(), params.getSize());
        return deptMapper.getDeptPageByCondition(page, params);
    }

    /**
     * 构造查询条件参数lamda函数方法
     *
     * @param params 传入条件参数
     * @return {@link LambdaQueryWrapper}
     */
    private static LambdaQueryWrapper<DepartmentEntity> getDeptLambdaQueryWrapper(DeptParam params) {
        return new LambdaQueryWrapper<DepartmentEntity>()
                .eq(Objects.nonNull(params.getId()), DepartmentEntity::getId, params.getId())
                .eq(StringUtils.isNotBlank(params.getDeptName()), DepartmentEntity::getDeptName, params.getDeptName())
                .eq(StringUtils.isNotBlank(params.getDeptNo()), DepartmentEntity::getDeptNo, params.getDeptNo())
                .eq(Objects.nonNull(params.getParentId()), DepartmentEntity::getParentId, params.getParentId())
                .eq(StringUtils.isNotBlank(params.getParentName()), DepartmentEntity::getParentName, params.getParentName())
                .eq(Objects.nonNull(params.getLeaderId()), DepartmentEntity::getLeaderId, params.getLeaderId())
                .eq(StringUtils.isNotBlank(params.getLeaderNo()), DepartmentEntity::getLeaderNo, params.getLeaderNo())
                .eq(true, DepartmentEntity::getDelFlag, UserConstant.BIZ_DATA_VALID);
    }

    @Override
    public DeptVO getDeptById(Long deptId) {
        Asserts.error(Objects.isNull(deptId), UserException.DEPT_ID_NULL);
        DepartmentEntity dept = deptMapper.selectById(deptId);
        return BeanCopyConverUtil.convertTo(dept, DeptVO::new);
    }

    @Override
    public List<DeptVO> getDeptListByIds(List<Long> deptIds) {
        Asserts.error(CollectionUtils.isEmpty(deptIds), UserException.DEPT_IDS_NULL);

        List<DepartmentEntity> deptList = deptMapper.selectBatchIds(deptIds);
        if (CollectionUtils.isEmpty(deptList)) {
            return new ArrayList<>();
        }
        return BeanCopyConverUtil.convertListTo(deptList, DeptVO::new);
    }

    @Override
    public DeptVO getDeptByNo(String deptNo) {
        LambdaQueryWrapper<DepartmentEntity> queryWrapper = new LambdaQueryWrapper<DepartmentEntity>()
                .eq(StringUtils.isNotBlank(deptNo), DepartmentEntity::getDeptNo, deptNo)
                .eq(true, DepartmentEntity::getDelFlag, UserConstant.BIZ_DATA_VALID);
        DepartmentEntity dept = deptMapper.selectOne(queryWrapper);
        return BeanCopyConverUtil.convertTo(dept, DeptVO::new);
    }

    @Override
    public List<DeptVO> getDeptListByNo(List<String> deptNoList) {
        Asserts.error(CollectionUtils.isEmpty(deptNoList), UserException.DEPT_IDS_NULL);
        LambdaQueryWrapper<DepartmentEntity> queryWrapper = new LambdaQueryWrapper<DepartmentEntity>()
                .in(true, DepartmentEntity::getDeptNo, deptNoList)
                .eq(true, DepartmentEntity::getDelFlag, UserConstant.BIZ_DATA_VALID);
        List<DepartmentEntity> deptList = deptMapper.selectList(queryWrapper);
        return BeanCopyConverUtil.convertListTo(deptList, DeptVO::new);
    }
}
