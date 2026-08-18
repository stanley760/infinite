package io.adana.infinite.system.interfaces.admin.post;

import io.adana.infinite.framework.common.domain.po.PageResult;
import io.adana.infinite.system.application.command.post.query.PostQueryHandler;
import io.adana.infinite.system.dto.query.PostPageQuery;
import io.adana.infinite.system.dto.response.PostResponse;
import io.adana.infinite.system.dto.response.PostSimpleResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 岗位查询控制器
 *
 * <p>直接注入查询处理器
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequestMapping("/system/posts/query")
@RequiredArgsConstructor
@Tag(name = "岗位管理", description = "岗位相关接口")
public class PostQueryController {

    private final PostQueryHandler postQueryHandler;

    @PostMapping("/page")
    @Operation(summary = "分页查询岗位")
    @PreAuthorize("@ss.hasPermission('system::post:query')")
    public PageResult<PostResponse> queryPostPage(@RequestBody PostPageQuery query) {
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
