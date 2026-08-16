package io.adana.infinite.system.infrastructure.repository;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.framework.common.utils.collection.CollectionOptional;
import io.adana.infinite.system.domain.model.aggregate.Menu;
import io.adana.infinite.system.domain.model.valueobject.MenuId;
import io.adana.infinite.system.domain.repository.MenuRepository;
import io.adana.infinite.system.infrastructure.converter.MenuConverter;
import io.adana.infinite.system.infrastructure.mapper.MenuMapper;
import io.adana.infinite.system.infrastructure.persistence.menu.MenuEntity;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.util.CollectionUtils;

/**
 * 菜单仓储实现
 *
 * @author stanley
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class MenuRepositoryImpl implements MenuRepository {

    private final MenuMapper menuMapper;
    private final MenuConverter menuConverter;

    @Override
    public Boolean save(Menu menu) {
        MenuEntity entity = menuConverter.toEntity(menu);
        Boolean result;
        if (entity.getId() == null) {
            // 新建：MyBatis-Flex 通过 @Id(keyType = Generator, value = "definedId") 自动生成 ID
            int insert = menuMapper.insert(entity);
            // 回填自动生成的 ID 到聚合根
            menu.assignId(new MenuId(entity.getId()));
            result = insert > 0;
        } else {
            int update = menuMapper.update(entity);
            result = update > 0;
        }

        return result;
    }

    @Override
    public Optional<Menu> findById(MenuId menuId) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("id = ?", menuId.getValue());
        MenuEntity entity = menuMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(entity).map(this::toMenu);
    }

    @Override
    public List<Menu> findByIds(List<Long> menuIds) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("id IN (?)", menuIds);
        List<MenuEntity> entities = menuMapper.selectListByQuery(queryWrapper);

        return CollectionOptional.ofNullable(entities).orElseGet(List::of).stream()
                .map(this::toMenu)
                .collect(Collectors.toList());
    }

    @Override
    public List<Menu> findByStatus(Integer status) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("status = ?", status).orderBy("sort", true);
        List<MenuEntity> entities = menuMapper.selectListByQuery(queryWrapper);

        return CollectionOptional.ofNullable(entities).orElseGet(List::of).stream()
                .map(this::toMenu)
                .collect(Collectors.toList());
    }

    @Override
    public List<Menu> findByParentId(Long parentId) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("parent_id = ?", parentId);
        List<MenuEntity> entities = menuMapper.selectListByQuery(queryWrapper);

        return CollectionOptional.ofNullable(entities).orElseGet(List::of).stream()
                .map(this::toMenu)
                .collect(Collectors.toList());
    }

    @Override
    public List<Menu> findAll() {
        QueryWrapper queryWrapper = QueryWrapper.create().orderBy("sort", true);
        List<MenuEntity> entities = menuMapper.selectListByQuery(queryWrapper);

        return CollectionOptional.ofNullable(entities).orElseGet(List::of).stream()
                .map(this::toMenu)
                .collect(Collectors.toList());
    }

    @Override
    public Boolean delete(Menu menu) {
        MenuEntity entity = menuConverter.toEntity(menu);
        return menuMapper.delete(entity) > 0;
    }

    @Override
    public Boolean deleteByIds(List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return false;
        }
        return menuMapper.deleteBatchByIds(ids) > 0;
    }

    @Override
    public long count() {
        QueryWrapper queryWrapper = QueryWrapper.create();
        return menuMapper.selectCountByQuery(queryWrapper);
    }

    private Menu toMenu(MenuEntity entity) {
        Menu menu = menuConverter.toDomain(entity);
        if (menu != null) {
            menu.clearDomainEvents();
        }
        return menu;
    }
}
