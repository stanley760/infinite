package io.adana.infinite.common.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import io.adana.infinite.common.system.domain.param.DeptPageParam;
import io.adana.infinite.common.system.domain.param.DeptParam;
import io.adana.infinite.common.system.domain.po.DepartmentEntity;
import io.adana.infinite.common.system.domain.vo.DeptVO;
import org.springframework.util.CollectionUtils;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author sakura
 * @date 2022/12/06 17:00
 */
public interface IDeptService extends IService<DepartmentEntity> {

    /**
     * 查询满足对应条件的部门列表
     *
     * @param params 传入条件参数
     * @return {@link java.util.List}
     */
    List<DeptVO> getDeptsByCondition(DeptParam params);

    /**
     * 分页查询，功能同上
     *
     * @param params 传入参数
     * @return {@link IPage}
     */
    IPage<DeptVO> getDeptPageByCondition(DeptPageParam params);

    /**
     * 根据id查询对应的部门详情信息
     *
     * @param deptId 部门id
     * @return {@link DeptVO}
     */
    DeptVO getDeptById(Long deptId);

    /**
     * 根据多个部门id获取对应的部门详情列表
     *
     * @param deptIds 部门id列表
     * @return {@link java.util.List}
     */
    List<DeptVO> getDeptListByIds(List<Long> deptIds);

    /**
     * 根据部门编号查询对应的部门详情信息
     *
     * @param deptNo 部门编号
     * @return {@link DeptVO}
     */
    DeptVO getDeptByNo(String deptNo);

    /**
     * 根据多个部门编号获取部门详情列表
     *
     * @param deptNoList 部门编号列表
     * @return {@link java.util.List}
     */
    List<DeptVO> getDeptListByNo(List<String> deptNoList);

    /**
     * 根据部门id匹配对应的map
     *
     * @param deptIds 部门id列表
     * @return {@link java.util.Map}
     */
    default Map<Long, DeptVO> getDeptMapById(List<Long> deptIds) {
        if (CollectionUtils.isEmpty(deptIds)) {
            return Collections.emptyMap();
        }

        List<DeptVO> deptList = getDeptListByIds(deptIds);
        if (CollectionUtils.isEmpty(deptList)) {
            return Collections.emptyMap();
        }
        // 防止重复的id在list转map导致程序报错
        deptList = deptList.stream().collect(Collectors.collectingAndThen(Collectors.toCollection(() -> new TreeSet<>(Comparator.comparing(DeptVO::getId))), ArrayList::new));
        return deptList.stream().collect(Collectors.toMap(DeptVO::getId, Function.identity()));
    }

    /**
     * 根据部门编号匹配对应的map
     *
     * @param deptNoList 部门编号列表
     * @return {@link java.util.Map}
     */
    default Map<String, DeptVO> getDeptMapByNo(List<String> deptNoList) {
        if (CollectionUtils.isEmpty(deptNoList)) {
            return Collections.emptyMap();
        }

        List<DeptVO> deptList = getDeptListByNo(deptNoList);
        boolean present = Optional.ofNullable(deptList).isPresent();
        if (present) {
            return Collections.emptyMap();
        }
        // 防止重复的id在list转map导致程序报错
        deptList = deptList.stream().collect(Collectors.collectingAndThen(Collectors.toCollection(() -> new TreeSet<>(Comparator.comparing(DeptVO::getDeptNo))), ArrayList::new));
        return deptList.stream().collect(Collectors.toMap(DeptVO::getDeptNo, Function.identity()));
    }
}
