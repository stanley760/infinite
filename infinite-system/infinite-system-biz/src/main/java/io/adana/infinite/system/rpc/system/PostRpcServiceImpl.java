package io.adana.infinite.system.rpc.system;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.system.api.post.PostRpcApi;
import io.adana.infinite.system.application.command.post.query.PostQueryHandler;
import io.adana.infinite.system.domain.repository.PostRepository;
import io.adana.infinite.system.dto.response.PostResponse;
import io.adana.infinite.system.dto.response.PostSimpleResponse;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.LoadbalanceRules;
import org.apache.dubbo.config.annotation.DubboService;

/**
 * 岗位 RPC 服务实现
 *
 * <p>RPC 接口仅暴露查询操作，符合跨服务调用不应触发命令的设计原则。
 *
 * @author stanley
 */
@Slf4j
@DubboService(
        version = RpcConstant.SYSTEM_VERSION,
        group = RpcConstant.SYSTEM_GROUP,
        timeout = 5000,
        retries = 2,
        loadbalance = LoadbalanceRules.ROUND_ROBIN)
@RequiredArgsConstructor
public class PostRpcServiceImpl implements PostRpcApi {

    private final PostQueryHandler postQueryHandler;
    private final PostRepository postRepository;

    @Override
    public List<PostResponse> getPostListByIds(Collection<Long> postIds) {
        log.info("RPC call: getPostListByIds, postIds={}", postIds);
        if (postIds == null || postIds.isEmpty()) {
            return List.of();
        }
        return postQueryHandler.findByIds(postIds);
    }

    @Override
    public List<PostSimpleResponse> getSimplePostList() {
        log.info("RPC call: getSimplePostList");
        return postQueryHandler.findSimpleList();
    }

    @Override
    public boolean validPostList(Collection<Long> postIds) {
        log.info("RPC call: validPostList, postIds={}", postIds);
        if (postIds == null || postIds.isEmpty()) {
            return true;
        }
        for (Long postId : postIds) {
            var post =
                    postRepository.findById(
                            new io.adana.infinite.system.domain.model.valueobject.PostId(postId));
            if (post.isEmpty() || !post.get().isEnabled()) {
                return false;
            }
        }
        return true;
    }
}
