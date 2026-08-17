package io.adana.infinite.system.interfaces.admin.post;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.system.application.command.post.PostCommandHandler;
import io.adana.infinite.system.application.command.post.PostCreateCommand;
import io.adana.infinite.system.application.command.post.PostUpdateCommand;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 岗位控制器
 *
 * <p>直接注入命令/查询处理器
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequestMapping("/system/posts")
@RequiredArgsConstructor
@Tag(name = "岗位管理", description = "岗位相关接口")
public class PostController {

    private final PostCommandHandler postCommandHandler;

    // ==================== 岗位 CRUD ====================

    @PostMapping
    @Operation(summary = "创建岗位")
    @PreAuthorize("@ss.hasPermission('system::post:create')")
    public BaseResponse<Long> createPost(@Valid @RequestBody PostCreateCommand command) {
        return BaseResponse.success(postCommandHandler.handleCreate(command));
    }

    @PutMapping("/{postId}")
    @Operation(summary = "更新岗位")
    @PreAuthorize("@ss.hasPermission('system::post:update')")
    public BaseResponse<Boolean> updatePost(
            @Parameter(description = "岗位ID") @PathVariable Long postId,
            @Valid @RequestBody PostUpdateCommand command) {
        command.setPostId(postId);
        return BaseResponse.of(postCommandHandler.handleUpdate(command), "更新岗位失败");
    }

    @DeleteMapping("/{postId}")
    @Operation(summary = "删除岗位")
    @PreAuthorize("@ss.hasPermission('system::post:delete')")
    public BaseResponse<Boolean> deletePost(
            @Parameter(description = "岗位ID") @PathVariable Long postId) {
        return BaseResponse.of(postCommandHandler.handleDelete(postId), "删除岗位失败");
    }

    @DeleteMapping("/batch")
    @Operation(summary = "批量删除岗位")
    @PreAuthorize("@ss.hasPermission('system::post:delete')")
    public BaseResponse<Boolean> deletePosts(@RequestBody @Valid List<Long> postIds) {
        return BaseResponse.of(postCommandHandler.handleBatchDelete(postIds), "批量删除岗位失败");
    }
}
