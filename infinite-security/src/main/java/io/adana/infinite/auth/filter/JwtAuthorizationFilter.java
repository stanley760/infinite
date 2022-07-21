package io.adana.infinite.auth.filter;

import com.google.common.collect.ImmutableList;
import io.adana.infinite.common.web.domain.consts.CommonConstant;
import io.adana.infinite.common.web.domain.consts.HeaderConstant;
import io.adana.infinite.common.web.domain.consts.KeyConstant;
import io.adana.infinite.common.web.domain.consts.SymbolConstant;
import io.adana.infinite.common.web.exception.Asserts;
import io.adana.infinite.common.web.exception.CommonBzException;
import io.adana.infinite.common.web.utils.JwtUtil;
import io.adana.infinite.common.web.utils.cache.RedisCache;
import io.adana.infinite.user.domain.dto.UserDto;
import io.adana.infinite.user.domain.po.CusUserDetail;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author sakura
 * @version 1.0
 * @description
 * @date 2020-12-29 16:35
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthorizationFilter extends OncePerRequestFilter {

    private final RedisCache redisCache;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        // get the data of the token.
        String token = request.getHeader(HeaderConstant.TOKEN_HEADER);

        if (StringUtils.isEmpty(token)) {
            SecurityContextHolder.clearContext();
            chain.doFilter(request, response);
            return;
        }
        boolean flag = token.startsWith(HeaderConstant.TOKEN_PREFIX);
        Asserts.error(flag, CommonBzException.TOKEN_ILLEGAL_IS_ERROR);

        Claims claims = JwtUtil.parseToken(token.substring(7));
        String userId = claims.getSubject();
        ImmutableList<String> list = ImmutableList.of(CommonConstant.PROJECT_COMMON_NAME,
                KeyConstant.REDIS_LOGIN_KEY, userId);

        String cacheKey = list.stream().collect(Collectors.joining(SymbolConstant.SYMBOL_COLON));
        CusUserDetail userDetail = redisCache.getCacheObj(cacheKey);
        Asserts.success(Objects.isNull(userDetail), CommonBzException.USER_INFO_NOT_NULL);
        UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(userDetail,
                null, userDetail.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authenticationToken);
        chain.doFilter(request, response);

    }
}
