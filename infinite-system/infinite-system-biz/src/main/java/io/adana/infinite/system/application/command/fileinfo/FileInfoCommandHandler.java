package io.adana.infinite.system.application.command.fileinfo;

import io.adana.infinite.system.domain.model.aggregate.FileInfo;
import io.adana.infinite.system.domain.repository.FileInfoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * CQRS 命令端 — 文件信息写操作
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FileInfoCommandHandler {

    private final FileInfoRepository fileInfoRepository;

    public Long handleCreate(FileInfoCreateCommand command) {
        FileInfo fileInfo =
                FileInfo.create(
                        command.getFileName(),
                        command.getFilePath(),
                        command.getFileSize(),
                        command.getFileExt(),
                        command.getMd5(),
                        command.getOperatorId(),
                        command.getOperatorName());
        fileInfoRepository.save(fileInfo);
        log.info(
                "[handleCreate] fileInfoId={}, fileName={}",
                fileInfo.getFileInfoId().getValue(),
                command.getFileName());
        return fileInfo.getFileInfoId().getValue();
    }
}
