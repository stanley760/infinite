package io.adana.infinite.common.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import io.adana.infinite.common.system.domain.po.MenuEntity;

import java.util.List;

/**
 * @author sakura
 */
public interface IMenuService extends IService<MenuEntity> {
    /**
     * get the menu's data list through the condition of name and type
     *
     * @param fuzzyName all fuzzy name (left fuzzy and right fuzzy)
     * @param type      menu's type
     * @return {@link java.util.List}
     */
    List<MenuEntity> getMenusByFuzzyCondition(String fuzzyName, Integer type);


    /**
     * get all menu from the condition of the name and the type.
     *
     * @param name menu's name
     * @param type menu's type
     * @return {@link java.util.List}
     */
    List<MenuEntity> getAllMenu(String name, Integer type);
}
