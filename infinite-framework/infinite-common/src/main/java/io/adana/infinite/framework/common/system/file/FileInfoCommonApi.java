package io.adana.infinite.framework.common.system.file;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.file.dto.FileInfoCreateReqDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 文件信息 RPC 服务接口
 *
 * <p>基于 Feign 实现跨服务调用，供 infinite-spring-boot-starter-web 等模块 在文件上传完成后保存文件元数据到数据库。
 *
 * @author stanley
 */
@FeignClient(
        name = RpcConstant.SYSTEM_NAME,
        fallbackFactory = FileInfoCommonApiFallbackFactory.class)
@Tag(name = "RPC 服务 - 文件信息")
public interface FileInfoCommonApi {

    String PREFIX = RpcConstant.SYSTEM_API_PREFIX + "/file-info";

    @PostMapping(PREFIX + "/create")
    @Operation(summary = "创建文件信息")
    BaseResponse<Long> createFileInfo(@RequestBody FileInfoCreateReqDTO reqDTO);
}
