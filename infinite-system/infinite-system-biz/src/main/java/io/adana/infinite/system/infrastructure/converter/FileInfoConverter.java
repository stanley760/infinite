package io.adana.infinite.system.infrastructure.converter;

import io.adana.infinite.system.domain.model.aggregate.FileInfo;
import io.adana.infinite.system.infrastructure.persistence.po.FileInfoEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/**
 * 文件信息转换器
 *
 * <p>toEntity 使用 MapStruct 自动映射，toDomain 保留手动实现（因为需要静态工厂方法 + clearDomainEvents）
 *
 * @author stanley
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface FileInfoConverter {

    @Mapping(source = "fileInfoId.value", target = "id")
    FileInfoEntity toEntity(FileInfo fileInfo);

    /**
     * 文件信息领域模型 ← 持久化对象
     *
     * <p>手动实现：需要 FileInfo.create() 静态工厂 + clearDomainEvents()
     */
    default FileInfo toDomain(FileInfoEntity entity) {
        if (entity == null) {
            return null;
        }
        FileInfo fileInfo =
                FileInfo.create(
                        entity.getFileName(),
                        entity.getFilePath(),
                        entity.getFileSize() != null ? entity.getFileSize() : 0L,
                        entity.getFileExt(),
                        entity.getMd5(),
                        entity.getCreatorId(),
                        entity.getCreatorName());
        fileInfo.setStatus(entity.getStatus());
        fileInfo.clearDomainEvents();
        return fileInfo;
    }
}
