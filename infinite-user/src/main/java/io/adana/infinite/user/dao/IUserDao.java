package io.adana.infinite.user.dao;

import cn.org.atool.fluent.mybatis.base.IBaseDao;
import cn.org.atool.fluent.mybatis.base.mapper.IEntityMapper;
import io.adana.infinite.user.domain.po.RolePO;
import io.adana.infinite.user.domain.po.UserPO;
import io.adana.infinite.user.domain.vo.UserVO;

import java.util.List;

/**
 * @author admin
 * @version 1.0
 * @description <pre>
 *   the interface of userMapper
 * </pre>
 * @date 2020/10/21 18:55
 */
public interface IUserDao extends IBaseDao<UserPO> {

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
    List<RolePO> getRolesByUserId(Long id);

    /**
     * 根据用户工号获取用户的角色列表信息
     *
     * @param userNo    用户工号
     * @return  {@link java.util.List}
     */
    List<RolePO> getRolesByUserNo(String userNo);

 }
