package io.adana.infinite.system.application.query;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.framework.common.domain.enums.CommonStatusEnum;
import io.adana.infinite.system.domain.repository.PostRepository;
import io.adana.infinite.system.dto.query.PostPageQuery;
import io.adana.infinite.system.dto.response.PostPageResponse;
import io.adana.infinite.system.dto.response.PostResponse;
import io.adana.infinite.system.dto.response.PostSimpleResponse;
import io.adana.infinite.system.infrastructure.converter.PostConverter;
import io.adana.infinite.system.infrastructure.mapper.PostMapper;
import io.adana.infinite.system.infrastructure.persistence.po.PostEntity;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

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
    public PostPageResponse findPage(PostPageQuery query) {
        QueryWrapper queryWrapper = QueryWrapper.create();

        if (query.getName() != null && !query.getName().isEmpty()) {
            queryWrapper.and("name LIKE {0}", "%" + query.getName() + "%");
        }
        if (query.getCode() != null && !query.getCode().isEmpty()) {
            queryWrapper.and("code LIKE {0}", "%" + query.getCode() + "%");
        }
        if (query.getStatus() != null) {
            queryWrapper.and("status = {0}", query.getStatus());
        }
        queryWrapper.orderBy("sort", true);

        Page<PostEntity> page = new Page<>(query.getPageNum(), query.getPageSize());
        Page<PostEntity> result = postMapper.paginate(page, queryWrapper);

        List<PostResponse> responses =
                result.getRecords().stream()
                        .map(postConverter::toResponse)
                        .collect(Collectors.toList());

        return PostPageResponse.builder()
                .pageNum((int) result.getPageNumber())
                .pageSize((int) result.getPageSize())
                .total(result.getTotalRow())
                .pages((int) result.getTotalPage())
                .records(responses)
                .build();
    }

    /** 根据ID查询岗位 */
    public PostResponse findById(Long postId) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("id = ?", postId);
        PostEntity entity = postMapper.selectOneByQuery(queryWrapper);
        return entity != null ? postConverter.toResponse(entity) : null;
    }

    /** 根据ID集合查询岗位列表 */
    public List<PostResponse> findByIds(Collection<Long> postIds) {
        if (postIds == null || postIds.isEmpty()) {
            return List.of();
        }
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("id IN (?)", postIds);
        List<PostEntity> entities = postMapper.selectListByQuery(queryWrapper);
        return entities.stream().map(postConverter::toResponse).collect(Collectors.toList());
    }

    /** 获取启用岗位的精简列表（用于下拉选择） */
    public List<PostSimpleResponse> findSimpleList() {
        return postRepository.findByStatus(CommonStatusEnum.ENABLE.getStatus()).stream()
                .sorted(Comparator.comparing(post -> post.getSort() != null ? post.getSort() : 0))
                .map(this::toSimpleResponse)
                .collect(Collectors.toList());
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
