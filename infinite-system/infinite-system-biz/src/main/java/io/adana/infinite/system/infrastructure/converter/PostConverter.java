package io.adana.infinite.system.infrastructure.converter;

import io.adana.infinite.system.domain.model.aggregate.Post;
import io.adana.infinite.system.domain.model.valueobject.PostId;
import io.adana.infinite.system.dto.response.PostResponse;
import io.adana.infinite.system.infrastructure.persistence.po.PostEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/**
 * 岗位转换器
 *
 * <p>toEntity 使用 MapStruct 自动映射，toDomain 保留手动实现（因为需要静态工厂方法 + clearDomainEvents）
 *
 * @author stanley
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface PostConverter {

    @Mapping(source = "postId.value", target = "id")
    PostEntity toEntity(Post post);

    PostResponse toResponse(PostEntity entity);

    /**
     * 岗位领域模型 ← 持久化对象
     *
     * <p>手动实现：需要 Post.create() 静态工厂 + clearDomainEvents()
     */
    default Post toDomain(PostEntity entity) {
        if (entity == null) return null;
        Post post =
                Post.create(
                        new PostId(entity.getId()),
                        entity.getCode(),
                        entity.getName(),
                        entity.getCreatorId(),
                        entity.getCreatorName());
        post.setSort(entity.getSort());
        post.setStatus(entity.getStatus());
        post.setRemark(entity.getRemark());
        post.clearDomainEvents();
        return post;
    }
}
