package io.adana.infinite.infrabase.biz.interfaces.admin;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.infrabase.biz.application.command.fileinfo.FileInfoCommandHandler;
import io.adana.infinite.infrabase.biz.application.command.fileinfo.FileInfoCreateCommand;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 文件信息控制器
 *
 * <p>直接注入命令处理器，消除应用服务门面层的冗余转发
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequestMapping("/infra/file-info")
@RequiredArgsConstructor
@Tag(name = "文件信息管理", description = "文件信息相关接口")
public class FileInfoController {

    private final FileInfoCommandHandler fileInfoCommandHandler;

    @PostMapping
    @Operation(summary = "创建文件信息")
    @PreAuthorize("@ss.hasPermission('infrabase::file-info:create')")
    public BaseResponse<Long> createFileInfo(@Valid @RequestBody FileInfoCreateCommand command) {
        return BaseResponse.success(fileInfoCommandHandler.handleCreate(command));
    }
}
