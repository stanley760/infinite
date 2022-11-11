package io.adana.infinite.user.dao.impl;

import cn.org.atool.fluent.mybatis.base.crud.IQuery;
import cn.org.atool.fluent.mybatis.base.crud.JoinBuilder;
import cn.org.atool.fluent.mybatis.base.crud.JoinToBuilder;
import cn.org.atool.fluent.mybatis.segment.JoinQuery;
import io.adana.infinite.common.web.domain.consts.CommonConstant;
import io.adana.infinite.common.web.utils.bean.BeanCopyConverUtil;
import io.adana.infinite.user.dao.intf.UserDao;
import io.adana.infinite.user.domain.dao.base.UserBaseDao;
import io.adana.infinite.user.domain.mapper.RoleMapper;
import io.adana.infinite.user.domain.mapper.UserMapper;
import io.adana.infinite.user.domain.po.RoleEntity;
import io.adana.infinite.user.domain.po.UserEntity;
import io.adana.infinite.user.domain.vo.UserVO;
import io.adana.infinite.user.domain.wrapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * UserDaoImpl: 数据操作接口实现
 * <p>
 * 这只是一个减少手工创建的模板文件
 * 可以任意添加方法和实现, 更改作者和重定义类名
 * <p/>@author Powered By Fluent Mybatis
 */
@Repository
@RequiredArgsConstructor
public class UserDaoImpl extends UserBaseDao implements UserDao {

    private final UserMapper userMapper;

    private final RoleMapper roleMapper;

    @Override
    public List<UserVO> queryUserListByUserName(String username) {
        UserQuery query = super.query()
                .where()
                .userName().likeRight(username)
                .and.delFlag().eq(CommonConstant.VALID_VALUE)
                .end();
        List<UserEntity> userList = userMapper.listObjs(query);
        return BeanCopyConverUtil.convertListTo(userList, UserVO::new);
    }

    @Override
    public List<RoleEntity> getRolesByUserId(Long id) {
        IQuery query = JoinBuilder
                .from(new RoleQuery("t1")
                        .where().delFlag().eq(CommonConstant.VALID_VALUE).end())
                .leftJoin(new UserRoleQuery("t2")
                        .where().id().eq(id).end())
                .on(l -> l.where.id(), r -> r.where.roleId()).endJoin()
                .build();

        return roleMapper.listObjs(query);
    }

    @Override
    public List<RoleEntity> getRolesByUserNo(String userNo) {
        return null;
    }
}
