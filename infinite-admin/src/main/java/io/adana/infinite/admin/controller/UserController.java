package io.adana.infinite.admin.controller;

import io.adana.infinite.admin.domain.param.UserParam;
import io.adana.infinite.admin.domain.vo.UserVO;
import io.adana.infinite.admin.service.UserService;
import io.adana.infinite.common.web.exception.BaseResponse;
import io.swagger.annotations.Api;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * @author sakura
 * @description: 系统用户控制层
 * @datetime 2023-01-16 10:00
 * @version: 1.0
 */
@Api(tags = "系统用户相关业务")
@RestController
@RequestMapping(value = "/admin/system/user")
public class UserController {

    @Autowired
    private UserService userService;

    @PostMapping(value = "/create_user.do")
    public BaseResponse<Boolean> createUserInfo(@RequestBody @Valid UserParam userParam) {
        boolean flag = userService.createUserInfo(userParam);
        return BaseResponse.success(flag);
    }
}
