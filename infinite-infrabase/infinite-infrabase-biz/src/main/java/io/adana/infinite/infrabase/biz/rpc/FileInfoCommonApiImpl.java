package io.adana.infinite.infrabase.biz.rpc;

import static io.adana.infinite.framework.common.exception.BaseResponse.success;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.file.FileInfoCommonApi;
import io.adana.infinite.framework.common.system.file.dto.FileInfoCreateReqDTO;
import io.adana.infinite.infrabase.biz.application.command.fileinfo.FileInfoCommandHandler;
import io.adana.infinite.infrabase.biz.application.command.fileinfo.FileInfoCreateCommand;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.LoadbalanceRules;
import org.apache.dubbo.config.annotation.DubboService;

/**
 * @author ss
 */
@Slf4j
@DubboService(
        version = RpcConstant.INFRABASE_VERSION,
        group = RpcConstant.INFRABASE_GROUP,
        timeout = 5000,
        retries = 2,
        loadbalance = LoadbalanceRules.ROUND_ROBIN)
@RequiredArgsConstructor
public class FileInfoCommonApiImpl implements FileInfoCommonApi {

    private final FileInfoCommandHandler fileInfoCommandHandler;

    @Override
    public BaseResponse<Long> createFileInfo(@Valid FileInfoCreateReqDTO reqDTO) {
        log.info("RPC call: createFileInfo, fileName={}", reqDTO.getFileName());
        FileInfoCreateCommand command = new FileInfoCreateCommand();
        command.setFileName(reqDTO.getFileName());
        command.setFilePath(reqDTO.getFilePath());
        command.setFileSize(reqDTO.getFileSize());
        command.setFileExt(reqDTO.getFileExt());
        command.setMd5(reqDTO.getMd5());
        Long fileInfoId = fileInfoCommandHandler.handleCreate(command);
        return success(fileInfoId);
    }
}
