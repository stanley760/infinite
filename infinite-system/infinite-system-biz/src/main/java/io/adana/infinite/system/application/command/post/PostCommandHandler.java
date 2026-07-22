package io.adana.infinite.system.application.command.post;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.id.api.DistributedIdApi;
import io.adana.infinite.system.domain.model.aggregate.Post;
import io.adana.infinite.system.domain.model.valueobject.PostId;
import io.adana.infinite.system.domain.repository.PostRepository;
import io.vavr.control.Try;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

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
    private final DistributedIdApi distributedIdApi;

    public Long handleCreate(PostCreateCommand command) {
        // 校验岗位编码唯一性
        if (postRepository.existsByCode(command.getCode())) {
            throw new ServerException("岗位编码已存在: " + command.getCode());
        }

        Long postId = generateId("system_post_id");
        Post post =
                Post.create(
                        new PostId(postId),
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
        log.info("[handleCreate] postId={}, code={}", postId, command.getCode());
        return postId;
    }

    public void handleUpdate(PostUpdateCommand command) {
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
        postRepository.save(post);
    }

    public void handleDelete(Long postId) {
        Post post = postRepository.findOrThrow(new PostId(postId));
        post.delete(0L, "system");
        postRepository.save(post);
    }

    public void handleBatchDelete(java.util.List<Long> postIds) {
        for (Long postId : postIds) {
            postRepository
                    .findById(new PostId(postId))
                    .ifPresent(
                            post -> {
                                post.delete(0L, "system");
                                postRepository.save(post);
                            });
        }
    }

    private Long generateId(String bizTag) {
        return Try.of(() -> distributedIdApi.getNextId(bizTag))
                .map(BaseResponse::getData)
                .map(Long::valueOf)
                .getOrElseThrow(e -> new ServerException("生成分布式ID服务发生异常错误", e));
    }
}
