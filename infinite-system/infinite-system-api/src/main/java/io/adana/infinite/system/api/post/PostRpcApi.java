package io.adana.infinite.system.api.post;

import io.adana.infinite.system.dto.response.PostResponse;
import io.adana.infinite.system.dto.response.PostSimpleResponse;
import java.util.Collection;
import java.util.List;

/**
 * 岗位 RPC 服务接口
 *
 * <p>基于 infinite-spring-boot-starter-rpc 实现，使用 Dubbo + Feign 混合调用方式
 *
 * <p>RPC 接口仅暴露查询操作和校验操作，符合跨服务调用不应触发命令的设计原则。
 *
 * @author infinite
 * @since 1.0.0
 */
public interface PostRpcApi {

    /**
     * 根据岗位ID集合查询岗位列表
     *
     * @param postIds 岗位ID集合
     * @return 岗位响应列表
     */
    List<PostResponse> getPostListByIds(Collection<Long> postIds);

    /**
     * 获取所有启用岗位的精简列表
     *
     * @return 岗位精简响应列表
     */
    List<PostSimpleResponse> getSimplePostList();

    /**
     * 校验岗位集合是否合法（存在且启用）
     *
     * @param postIds 岗位ID集合
     * @return true-合法 false-不合法
     */
    boolean validPostList(Collection<Long> postIds);
}
