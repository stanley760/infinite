package io.adana.infinite.user.api;

import com.baomidou.mybatisplus.extension.service.IService;
import io.adana.infinite.user.domain.po.DepartmentEntity;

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
