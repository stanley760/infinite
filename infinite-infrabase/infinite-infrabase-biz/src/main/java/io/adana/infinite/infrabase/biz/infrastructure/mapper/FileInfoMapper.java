package io.adana.infinite.infrabase.biz.infrastructure.mapper;

import com.mybatisflex.core.BaseMapper;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.FileInfoEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文件信息 Mapper 接口
 *
 * @author stanley
 */
@Mapper
public interface FileInfoMapper extends BaseMapper<FileInfoEntity> {}
