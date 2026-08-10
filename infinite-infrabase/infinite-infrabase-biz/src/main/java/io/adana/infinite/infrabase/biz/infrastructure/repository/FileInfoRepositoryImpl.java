package io.adana.infinite.infrabase.biz.infrastructure.repository;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.FileInfo;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.FileInfoId;
import io.adana.infinite.infrabase.biz.domain.repository.FileInfoRepository;
import io.adana.infinite.infrabase.biz.infrastructure.converter.FileInfoConverter;
import io.adana.infinite.infrabase.biz.infrastructure.mapper.FileInfoMapper;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.FileInfoEntity;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * 文件信息仓储实现
 *
 * @author stanley
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class FileInfoRepositoryImpl implements FileInfoRepository {

    private final FileInfoMapper fileInfoMapper;
    private final FileInfoConverter fileInfoConverter;

    @Override
    public boolean save(FileInfo fileInfo) {
        FileInfoEntity entity = fileInfoConverter.toEntity(fileInfo);
        boolean result;
        if (entity.getId() == null) {
            int save = fileInfoMapper.insert(entity);
            result = save > 0;
            // 回填自动生成的 ID 到聚合根
            fileInfo.assignId(new FileInfoId(entity.getId()));
        } else {
            int update = fileInfoMapper.update(entity);
            result = update > 0;
        }
        return result;
    }

    @Override
    public Optional<FileInfo> findById(FileInfoId fileInfoId) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("id = ?", fileInfoId.getValue());
        FileInfoEntity entity = fileInfoMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(entity).map(this::toFileInfo);
    }

    @Override
    public Boolean delete(FileInfo fileInfo) {
        FileInfoEntity entity = fileInfoConverter.toEntity(fileInfo);
        int delete = fileInfoMapper.delete(entity);
        return delete > 0;
    }

    private FileInfo toFileInfo(FileInfoEntity entity) {
        FileInfo fileInfo = fileInfoConverter.toDomain(entity);
        if (fileInfo != null) {
            fileInfo.clearDomainEvents();
        }
        return fileInfo;
    }
}
