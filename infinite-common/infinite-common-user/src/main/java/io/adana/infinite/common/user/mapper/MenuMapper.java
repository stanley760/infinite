package io.adana.infinite.common.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.adana.infinite.common.user.domain.po.MenuEntity;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * @author sakura
 * @date 2022-11-29 11:00
 */
@Mapper
public interface MenuMapper extends BaseMapper<MenuEntity> {

    /**
     * get the list of menu's info
     *
     * @param fuzzyName all fuzzy name (left fuzzy and right fuzzy)
     * @param type      menu's type
     * @return {@link java.util.List}
     */
    List<MenuEntity> getMenusByFuzzyCondition(String fuzzyName, Integer type);
}
