package io.adana.infinite.security.controller;

import io.adana.infinite.common.dependencies.controller.InfiniteCommonController;
import io.adana.infinite.common.dependencies.exception.BaseResponse;
import io.adana.infinite.common.dependencies.utils.JacksonUtil;
import io.adana.infinite.security.domain.params.UserLoginParam;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author sakura
 * @date 2022/11/13 13:59
 */
@Slf4j
@Api(value = "用户操作controller")
@RestController
@RequestMapping("/login")
@RequiredArgsConstructor
public class LoginController extends InfiniteCommonController<BaseResponse> {

    @ApiOperation(value = "用户注册", notes = "用户注册", produces = "application/json;charset=utf-8")
    @PostMapping("/sign_up.do")
    public BaseResponse<Boolean> signUp() {

        return BaseResponse.success();
    }

    @ApiOperation(value = "用户登录", notes = "用户登录", produces = "application/json;charset=utf-8")
    @PostMapping("/sign_in.do")
    public BaseResponse<Boolean> signIn(UserLoginParam params) {
        log.info("the parameters:{}", JacksonUtil.toJsonString(params));
        return BaseResponse.success();
    }
}
