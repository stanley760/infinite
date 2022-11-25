package io.adana.infinite.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.adana.infinite.user.domain.po.RoleEntity;
import io.adana.infinite.user.domain.po.UserEntity;
import io.adana.infinite.user.domain.vo.UserVO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * UserDao: 数据操作接口
 *
 * 这只是一个减少手工创建的模板文件
 * 可以任意添加方法和实现, 更改作者和重定义类名
 * <p/>@author Powered By Fluent Mybatis
 */
@Mapper
public interface UserMapper extends BaseMapper<UserEntity> {

    /**
     * 根据唯一性条件查询用户基本信息
     * @param condition 条件参数
     * @return  {@link UserVO}
     */
    UserVO getUserInfoByCondition(String condition);

    /**
     * 根据真实名称查询用户基本信息列表
     *
     * @param username  用户真实名字
     * @return  {@link java.util.List}
     */
    List<UserVO> queryUserListByUserName(String username);

    /**
     * 根据用户id查询该用户的角色记录
     *
     * @param id    用户id
     * @return  {@link java.util.List}
     */
    List<RoleEntity> getRolesByUserId(Long id);

    /**
     * 根据用户工号获取用户的角色列表信息
     *
     * @param userNo    用户工号
     * @return  {@link java.util.List}
     */
    List<RoleEntity> getRolesByUserNo(String userNo);
}
