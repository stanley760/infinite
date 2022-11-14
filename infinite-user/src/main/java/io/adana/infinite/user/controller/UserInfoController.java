package io.adana.infinite.user.controller;

import io.adana.infinite.common.web.controller.InfiniteCommonController;
import io.adana.infinite.common.web.exception.BaseResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


/**
 * todo controller统一使用对象BaseResponse包装后返回数据
 * @author sakura
 */
@Slf4j
@RestController
@RequestMapping(value = "/user")
public class UserInfoController extends InfiniteCommonController<BaseResponse> {


}
