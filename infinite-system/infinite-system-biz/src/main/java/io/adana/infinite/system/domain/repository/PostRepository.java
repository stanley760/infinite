package io.adana.infinite.system.domain.repository;

import io.adana.infinite.framework.common.exception.AggregateNotFoundException;
import io.adana.infinite.system.domain.model.aggregate.Post;
import io.adana.infinite.system.domain.model.valueobject.PostId;
import java.util.List;
import java.util.Optional;

/**
 * 岗位仓储接口
 *
 * <p>定义岗位聚合根的持久化操作
 */
public interface PostRepository {

    Boolean save(Post post);

    Optional<Post> findById(PostId postId);

    Optional<Post> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long excludePostId);

    List<Post> findByIds(List<Long> postIds);

    List<Post> findByStatus(Integer status);

    List<Post> findAll();

    Boolean delete(Post post);

    Boolean deleteByIds(List<Long> ids);

    long count();

    default Post findOrThrow(PostId postId) {
        return findById(postId)
                .orElseThrow(() -> new AggregateNotFoundException("Post", postId.getValue()));
    }
}
