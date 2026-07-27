package io.adana.infinite.system.application.command.post;

import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.system.domain.model.aggregate.Post;
import io.adana.infinite.system.domain.model.valueobject.PostId;
import io.adana.infinite.system.domain.repository.PostRepository;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

/**
 * CQRS 命令端 — 岗位写操作
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PostCommandHandler {

    private final PostRepository postRepository;

    public Long handleCreate(PostCreateCommand command) {
        // 校验岗位编码唯一性
        if (postRepository.existsByCode(command.getCode())) {
            throw new ServerException("岗位编码已存在: " + command.getCode());
        }

        // 岗位ID 由持久化层自动生成
        Post post =
                Post.create(
                        command.getCode(),
                        command.getName(),
                        command.getOperatorId(),
                        command.getOperatorName());
        post.setSort(command.getSort());
        if (command.getStatus() != null) {
            post.setStatus(command.getStatus());
        }
        post.setRemark(command.getRemark());

        postRepository.save(post);
        log.info(
                "[handleCreate] postId={}, code={}",
                post.getPostId().getValue(),
                command.getCode());
        return post.getPostId().getValue();
    }

    public Boolean handleUpdate(PostUpdateCommand command) {
        Post post = postRepository.findOrThrow(new PostId(command.getPostId()));

        // 校验编码唯一性（排除自身）
        if (command.getCode() != null
                && postRepository.existsByCodeAndIdNot(command.getCode(), command.getPostId())) {
            throw new ServerException("岗位编码已存在: " + command.getCode());
        }

        post.changeName(command.getName());
        post.setSort(command.getSort());
        if (command.getStatus() != null) {
            post.changeStatus(command.getStatus());
        }
        post.setRemark(command.getRemark());
        return postRepository.save(post);
    }

    public Boolean handleDelete(Long postId) {
        Post post = postRepository.findOrThrow(new PostId(postId));
        post.delete(0L, "system");
        return postRepository.delete(post);
    }

    public Boolean handleBatchDelete(java.util.List<Long> postIds) {

        if (CollectionUtils.isEmpty(postIds)) {
            return false;
        }
        List<Long> ids = postIds.stream().filter(Objects::nonNull).toList();
        if (CollectionUtils.isEmpty(ids)) {
            return false;
        }
        return postRepository.deleteByIds(postIds);
    }
}
