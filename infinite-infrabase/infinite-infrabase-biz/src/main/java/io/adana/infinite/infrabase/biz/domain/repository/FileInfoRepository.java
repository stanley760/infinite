package io.adana.infinite.infrabase.biz.domain.repository;

import io.adana.infinite.framework.common.exception.AggregateNotFoundException;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.FileInfo;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.FileInfoId;
import java.util.Optional;

/**
 * 文件信息仓储接口
 *
 * <p>定义文件信息聚合根的持久化操作
 *
 * @author stanley
 */
public interface FileInfoRepository {

    boolean save(FileInfo fileInfo);

    Optional<FileInfo> findById(FileInfoId fileInfoId);

    Boolean delete(FileInfo fileInfo);

    default FileInfo findOrThrow(FileInfoId fileInfoId) {
        return findById(fileInfoId)
                .orElseThrow(
                        () -> new AggregateNotFoundException("FileInfo", fileInfoId.getValue()));
    }
}
