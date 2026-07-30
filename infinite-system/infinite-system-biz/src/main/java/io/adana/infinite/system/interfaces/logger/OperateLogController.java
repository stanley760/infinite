package io.adana.infinite.system.interfaces.logger;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.system.application.command.logger.OperateLogCommandHandler;
import io.adana.infinite.system.application.command.logger.OperateLogCreateCommand;
import io.adana.infinite.system.application.command.role.RoleCreateCommand;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-07-30 11:36
 */
@Slf4j
@RestController
@RequestMapping("/system/operate-log")
@RequiredArgsConstructor
@Tag(name = "操作日志", description = "操作日志相关接口")
public class OperateLogController {

    private final OperateLogCommandHandler commandHandler;

}
