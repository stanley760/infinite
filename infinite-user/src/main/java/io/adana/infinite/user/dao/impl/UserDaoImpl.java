package io.adana.infinite.user.dao.impl;

import io.adana.infinite.user.dao.UserDao;
import io.adana.infinite.user.domain.po.RoleEntity;
import io.adana.infinite.user.domain.vo.UserVO;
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
public class UserDaoImpl implements UserDao {


    @Override
    public UserVO getUserInfoByCondition(String condition) {
       return null;
    }

    @Override
    public List<UserVO> queryUserListByUserName(String username) {
        return null;
    }

    @Override
    public List<RoleEntity> getRolesByUserId(Long id) {

        return null;
    }

    @Override
    public List<RoleEntity> getRolesByUserNo(String userNo) {
        return null;
    }
}
