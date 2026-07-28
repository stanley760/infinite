package io.adana.infinite.system.rpc;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.file.FileInfoCommonApi;
import io.adana.infinite.framework.common.system.file.dto.FileInfoCreateReqDTO;
import io.adana.infinite.system.application.command.fileinfo.FileInfoCommandHandler;
import io.adana.infinite.system.application.command.fileinfo.FileInfoCreateCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 文件信息 RPC 服务实现
 *
 * <p>提供跨服务的文件信息创建能力，供其他模块在文件上传完成后保存文件元数据。
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequiredArgsConstructor
public class FileInfoCommonApiImpl implements FileInfoCommonApi {

    private final FileInfoCommandHandler fileInfoCommandHandler;

    @Override
    public BaseResponse<Long> createFileInfo(@RequestBody FileInfoCreateReqDTO reqDTO) {
        log.info("RPC call: createFileInfo, fileName={}", reqDTO.getFileName());
        FileInfoCreateCommand command = new FileInfoCreateCommand();
        command.setFileName(reqDTO.getFileName());
        command.setFilePath(reqDTO.getFilePath());
        command.setFileSize(reqDTO.getFileSize());
        command.setFileExt(reqDTO.getFileExt());
        command.setMd5(reqDTO.getMd5());
        command.setOperatorId(0L);
        command.setOperatorName("system");
        Long fileInfoId = fileInfoCommandHandler.handleCreate(command);
        return BaseResponse.success(fileInfoId);
    }
}
