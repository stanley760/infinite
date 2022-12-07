package io.adana.infinite.common.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.adana.infinite.common.system.api.IMenuApi;
import io.adana.infinite.common.system.domain.constant.UserConstant;
import io.adana.infinite.common.system.domain.po.MenuEntity;
import io.adana.infinite.common.system.mapper.MenuMapper;
import io.adana.infinite.common.system.service.IMenuService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.dubbo.common.utils.CollectionUtils;
import org.apache.dubbo.config.annotation.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author sakura
 * @description: menu business's layer.
 * @datetime 2022-11-29 11:01
 * @version: 1.0
 */
@Service(version = UserConstant.SERVICE_VERSION, group = UserConstant.SERVICE_GROUP)
@RequiredArgsConstructor
public class MenuServiceImpl extends ServiceImpl<MenuMapper, MenuEntity> implements IMenuService, IMenuApi {

    private final MenuMapper menuMapper;

    /**
     * get the list of menu's info
     *
     * @param fuzzyName all fuzzy name (left fuzzy and right fuzzy)
     * @param type      menu's type
     * @return {@link java.util.List}
     */
    @Override
    public List<MenuEntity> getMenusByFuzzyCondition(String fuzzyName, Integer type) {
        List<MenuEntity> menuEntityList = menuMapper.getMenusByFuzzyCondition(fuzzyName, type);
        if (CollectionUtils.isEmpty(menuEntityList)) {
            return new ArrayList<>();
        }
        List<MenuEntity> collect = menuEntityList.stream().filter(ls -> ObjectUtils.equals(ls.getDelFlag(), UserConstant.BIZ_DATA_VALID)).collect(Collectors.toList());
        if (CollectionUtils.isEmpty(collect)) {
            return new ArrayList<>();
        }
        return collect;
    }

    /**
     * get all menu from the condition of the name and the type.
     *
     * @param name menu's name
     * @param type menu's type
     * @return {@link java.util.List}
     */
    @Override
    public List<MenuEntity> getAllMenu(String name, Integer type) {
        LambdaQueryWrapper<MenuEntity> queryWrapper = new LambdaQueryWrapper<MenuEntity>()
                .eq(StringUtils.isNotEmpty(name), MenuEntity::getMenuName, name)
                .eq(Objects.nonNull(type), MenuEntity::getType, type)
                .eq(true, MenuEntity::getDelFlag, UserConstant.BIZ_DATA_VALID);
        return this.list(queryWrapper);
    }
}
