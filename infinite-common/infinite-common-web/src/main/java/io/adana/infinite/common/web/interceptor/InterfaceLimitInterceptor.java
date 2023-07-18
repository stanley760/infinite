package io.adana.infinite.common.web.interceptor;

import io.adana.infinite.common.cache.annotation.RateLimit;
import io.adana.infinite.common.cache.config.RedisConfig;
import io.adana.infinite.common.dependencies.domain.consts.SymbolConstant;
import io.adana.infinite.common.dependencies.domain.enums.ResultCodeEnum;
import io.adana.infinite.common.dependencies.exception.BaseResponse;
import io.adana.infinite.common.dependencies.utils.GsonUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.handler.HandlerInterceptorAdapter;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * @author sakura
 * @version 1.1
 * @date 2020-02-19 09:46
 * @description AccessInterfaceLimitInterceptor
 * @scope io.adana.infinite.admin
 */
@Component
public class InterfaceLimitInterceptor extends HandlerInterceptorAdapter {
    @Autowired
    @Qualifier("redisCusTemplate")
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private RedisConfig redisConfig;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        Objects.requireNonNull(request, "the param of request must be not null");
        Objects.requireNonNull(response, "the param of response must be not null");
        Objects.requireNonNull(handler, "the param of handler must be not null");
        if (handler instanceof HandlerMethod) {
            RateLimit rateLimit = ((HandlerMethod) handler).getMethodAnnotation(RateLimit.class);
            if (Objects.isNull(rateLimit)) {
                return true;
            }
            int maxCount = rateLimit.maxCount();
            int expireTime = rateLimit.expireTime();
            boolean hasLogin = rateLimit.toSigneIn();

            if (hasLogin) {
                //TODO 判断是否登录

            }
            String ip = request.getRemoteAddr();
            String key = request.getServletPath() + SymbolConstant.SYMBOL_COLON + ip;
            ValueOperations<String, Object> operations = redisConfig.valueOperations(redisTemplate);
            Integer count = (Integer) operations.get(key);
            if (Objects.isNull(count) || count == -1) {
                operations.set(key, 1, expireTime, TimeUnit.SECONDS);
                return true;
            } else if (count < maxCount) {
                count++;
                operations.set(key, count, 0);
                return true;
            } else {
                responseInfo(response, ResultCodeEnum.RESULT_OPERATE_FREQUENTLY);
                return false;
            }
        }
        return true;
    }

    private void responseInfo(HttpServletResponse response, ResultCodeEnum code) throws IOException {
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=utf-8");
        BaseResponse<Object> baseResponse = new BaseResponse<>(code,null);
        response.getWriter().write(GsonUtil.toJson(baseResponse));
    }
}
