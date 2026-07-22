package io.adana.infinite.system.interfaces;

import io.adana.infinite.system.application.command.post.PostCommandHandler;
import io.adana.infinite.system.application.command.post.PostCreateCommand;
import io.adana.infinite.system.application.command.post.PostUpdateCommand;
import io.adana.infinite.system.application.query.PostQueryHandler;
import io.adana.infinite.system.dto.query.PostPageQuery;
import io.adana.infinite.system.dto.response.PostPageResponse;
import io.adana.infinite.system.dto.response.PostResponse;
import io.adana.infinite.system.dto.response.PostSimpleResponse;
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
 * <p>直接注入命令/查询处理器，消除应用服务门面层的冗余转发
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
    private final PostQueryHandler postQueryHandler;

    // ==================== 岗位 CRUD ====================

    @PostMapping
    @Operation(summary = "创建岗位")
    @PreAuthorize("@ss.hasPermission('system::post:create')")
    public Long createPost(@Valid @RequestBody PostCreateCommand command) {
        return postCommandHandler.handleCreate(command);
    }

    @PutMapping("/{postId}")
    @Operation(summary = "更新岗位")
    @PreAuthorize("@ss.hasPermission('system::post:update')")
    public void updatePost(
            @Parameter(description = "岗位ID") @PathVariable Long postId,
            @Valid @RequestBody PostUpdateCommand command) {
        command.setPostId(postId);
        postCommandHandler.handleUpdate(command);
    }

    @DeleteMapping("/{postId}")
    @Operation(summary = "删除岗位")
    @PreAuthorize("@ss.hasPermission('system::post:delete')")
    public void deletePost(@Parameter(description = "岗位ID") @PathVariable Long postId) {
        postCommandHandler.handleDelete(postId);
    }

    @DeleteMapping("/batch")
    @Operation(summary = "批量删除岗位")
    @PreAuthorize("@ss.hasPermission('system::post:delete')")
    public void deletePosts(@RequestBody List<Long> postIds) {
        postCommandHandler.handleBatchDelete(postIds);
    }

    // ==================== 岗位查询 ====================

    @PostMapping("/page")
    @Operation(summary = "分页查询岗位")
    @PreAuthorize("@ss.hasPermission('system::post:query')")
    public PostPageResponse queryPostPage(@RequestBody PostPageQuery query) {
        return postQueryHandler.findPage(query);
    }

    @GetMapping("/{postId}")
    @Operation(summary = "查询岗位详情")
    @PreAuthorize("@ss.hasPermission('system::post:query')")
    public PostResponse queryPostDetail(
            @Parameter(description = "岗位ID") @PathVariable Long postId) {
        return postQueryHandler.findById(postId);
    }

    @GetMapping("/simple-list")
    @Operation(summary = "获取岗位精简列表", description = "只包含启用的岗位，主要用于前端的下拉选项")
    public List<PostSimpleResponse> getSimplePostList() {
        return postQueryHandler.findSimpleList();
    }
}
