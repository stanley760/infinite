package io.adana.infinite.admin.api;

import com.baomidou.mybatisplus.extension.service.IService;
import io.adana.infinite.admin.domain.po.DepartmentEntity;

import java.util.List;

/**
 * @author sakura
 */
public interface IDeptService extends IService<DepartmentEntity> {

    /**
     * @return
     */
    List<DepartmentEntity> getAllDepts();
}
