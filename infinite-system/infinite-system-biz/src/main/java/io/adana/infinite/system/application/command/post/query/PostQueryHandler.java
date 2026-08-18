package io.adana.infinite.system.application.command.post.query;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.framework.common.domain.enums.CommonStatusEnum;
import io.adana.infinite.framework.common.domain.po.PageResult;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.system.domain.exception.UserDomainException;
import io.adana.infinite.system.domain.repository.PostRepository;
import io.adana.infinite.system.dto.query.PostPageQuery;
import io.adana.infinite.system.dto.response.PostResponse;
import io.adana.infinite.system.dto.response.PostSimpleResponse;
import io.adana.infinite.system.infrastructure.converter.PostConverter;
import io.adana.infinite.system.infrastructure.mapper.PostMapper;
import io.adana.infinite.system.infrastructure.persistence.post.PostEntity;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

/**
 * CQRS 查询端 — 岗位所有读操作
 *
 * <p>查询端直接使用 Mapper + PO，绕过领域模型以提升读取性能。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PostQueryHandler {

    private final PostMapper postMapper;
    private final PostRepository postRepository;
    private final PostConverter postConverter;

    /** 分页查询岗位 */
    public PageResult<PostResponse> findPage(PostPageQuery query) {
        Page<PostEntity> result = postMapper.findPage(query);
        return PageResult.of(result, postConverter::toResponse);
    }

    /** 根据ID查询岗位 */
    public PostResponse findById(Long postId) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("id = ?", postId);
        PostEntity entity = postMapper.selectOneByQuery(queryWrapper);
        return entity != null ? postConverter.toResponse(entity) : null;
    }

    /** 根据ID集合查询岗位列表 */
    public List<PostResponse> findByIds(Collection<Long> postIds) {
        if (postIds == null || postIds.isEmpty()) {
            return List.of();
        }
        QueryWrapper queryWrapper = QueryWrapper.create().where("id IN (?)", postIds);
        List<PostEntity> entities = postMapper.selectListByQuery(queryWrapper);
        if (CollectionUtils.isEmpty(entities)) {
            return List.of();
        }
        return entities.stream().map(postConverter::toResponse).toList();
    }

    /** 获取启用岗位的精简列表（用于下拉选择） */
    public List<PostSimpleResponse> findSimpleList() {
        return postRepository.findByStatus(CommonStatusEnum.ENABLE.getStatus()).stream()
                .sorted(Comparator.comparing(post -> post.getSort() != null ? post.getSort() : 0))
                .map(this::toSimpleResponse)
                .toList();
    }

    /**
     * 校验岗位列表中的岗位均存在且处于启用状态。
     *
     * <p>用户创建/更新时调用，防止分配不存在或已禁用的岗位。
     *
     * @param postIds 岗位ID集合（null 或空则跳过）
     */
    public void validatePostList(Collection<Long> postIds) {
        if (postIds == null || postIds.isEmpty()) {
            return;
        }
        for (Long postId : postIds) {
            if (postId == null) {
                continue;
            }
            QueryWrapper queryWrapper = QueryWrapper.create().where("id = ?", postId);
            PostEntity entity = postMapper.selectOneByQuery(queryWrapper);
            if (entity == null || !CommonStatusEnum.ENABLE.getStatus().equals(entity.getStatus())) {
                throw new ServerException(
                        UserDomainException.POST_NOT_FOUND_OR_DISABLED.getMsg(),
                        UserDomainException.POST_NOT_FOUND_OR_DISABLED.getCode());
            }
        }
    }

    private PostSimpleResponse toSimpleResponse(
            io.adana.infinite.system.domain.model.aggregate.Post post) {
        return PostSimpleResponse.builder()
                .id(post.getPostId().getValue())
                .code(post.getCode())
                .name(post.getName())
                .sort(post.getSort())
                .build();
    }
}
