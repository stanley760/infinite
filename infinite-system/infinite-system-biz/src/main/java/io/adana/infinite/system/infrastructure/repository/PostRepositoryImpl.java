package io.adana.infinite.system.infrastructure.repository;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.framework.common.utils.collection.CollectionOptional;
import io.adana.infinite.system.domain.model.aggregate.Post;
import io.adana.infinite.system.domain.model.valueobject.PostId;
import io.adana.infinite.system.domain.repository.PostRepository;
import io.adana.infinite.system.infrastructure.converter.PostConverter;
import io.adana.infinite.system.infrastructure.mapper.PostMapper;
import io.adana.infinite.system.infrastructure.persistence.po.PostEntity;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * 岗位仓储实现
 *
 * @author stanley
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class PostRepositoryImpl implements PostRepository {

    private final PostMapper postMapper;
    private final PostConverter postConverter;

    @Override
    public Post save(Post post) {
        PostEntity entity = postConverter.toEntity(post);

        if (entity.getId() == null) {
            // 新建：MyBatis-Flex 通过 @Id(keyType = Generator, value = "definedId") 自动生成 ID
            postMapper.insert(entity);
            // 回填自动生成的 ID 到聚合根
            post.assignId(new PostId(entity.getId()));
        } else {
            postMapper.update(entity);
        }

        return post;
    }

    @Override
    public Optional<Post> findById(PostId postId) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("id = ?", postId.getValue());
        PostEntity entity = postMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(entity).map(this::toPost);
    }

    @Override
    public Optional<Post> findByCode(String code) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("code = ?", code);
        PostEntity entity = postMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(entity).map(this::toPost);
    }

    @Override
    public boolean existsByCode(String code) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("code = ?", code);
        return postMapper.selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public boolean existsByCodeAndIdNot(String code, Long excludePostId) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("code = ?", code).and("id != ?", excludePostId);
        return postMapper.selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public List<Post> findByIds(List<Long> postIds) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("id IN (?)", postIds);
        List<PostEntity> entities = postMapper.selectListByQuery(queryWrapper);

        return CollectionOptional.ofNullable(entities).orElseGet(List::of).stream()
                .map(this::toPost)
                .collect(Collectors.toList());
    }

    @Override
    public List<Post> findByStatus(Integer status) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("status = ?", status).orderBy("sort", true);
        List<PostEntity> entities = postMapper.selectListByQuery(queryWrapper);

        return CollectionOptional.ofNullable(entities).orElseGet(List::of).stream()
                .map(this::toPost)
                .collect(Collectors.toList());
    }

    @Override
    public List<Post> findAll() {
        QueryWrapper queryWrapper = QueryWrapper.create().orderBy("sort", true);
        List<PostEntity> entities = postMapper.selectListByQuery(queryWrapper);

        return CollectionOptional.ofNullable(entities).orElseGet(List::of).stream()
                .map(this::toPost)
                .collect(Collectors.toList());
    }

    @Override
    public void delete(Post post) {
        PostEntity entity = postConverter.toEntity(post);
        postMapper.delete(entity);
    }

    @Override
    public long count() {
        QueryWrapper queryWrapper = QueryWrapper.create();
        return postMapper.selectCountByQuery(queryWrapper);
    }

    private Post toPost(PostEntity entity) {
        Post post = postConverter.toDomain(entity);
        if (post != null) {
            post.clearDomainEvents();
        }
        return post;
    }
}
