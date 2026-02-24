package io.adana.infinite.gateway.filter;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.NettyWriteResponseFilter;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.web.server.ServerWebExchange;

import com.google.common.net.HttpHeaders;

import reactor.core.publisher.Mono;

/**
 * @description corsOriginal header filter
 * @author stanley
 * @date 2023/10/28 13:57
 * @version v1.0
 **/
@Component
public class CorsResponseHeaderFilter implements GlobalFilter, Ordered {

    /**
     * filter some headers contains the same one.
     * 
     * @date 2023/10/28 14:00:09
     * @param exchange related properties and features
     * @param chain webFilter
     * @return {@link Mono}
     */
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        final String asterisk = "*";
        return chain.filter(exchange).then(Mono.fromRunnable(() -> exchange.getResponse().getHeaders().entrySet()
            .stream().filter(key -> !CollectionUtils.isEmpty(key.getValue()))
            .filter(key -> StringUtils.equalsAny(key.getKey(), HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
                    HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, HttpHeaders.VARY)).forEach(ls -> {

                if (StringUtils.equals(ls.getKey(), HttpHeaders.VARY)) {
                    // get all unique elements on list.
                    ls.setValue(ls.getValue().stream().distinct().collect(Collectors.toList()));

                } else {
                    List<String> list = new ArrayList<>();
                    if (CollectionUtils.contains((Iterator<?>)ls.getValue(), asterisk)) {
                        // get the symbol which is an asterisk.
                        list.add(asterisk);
                        ls.setValue(list);
                    } else {
                        // get the first value.
                        list.add(ls.getValue().get(0));
                        ls.setValue(list);
                    }
                }

            })));
    }

    /**
     * set the order behind the NettyWriteResponseFilter.
     * 
     * @author stanley
     * @date 2023/10/28 14:02:10
     * @return {@link int}
     */
    @Override
    public int getOrder() {
        return NettyWriteResponseFilter.WRITE_RESPONSE_FILTER_ORDER + 1;
    }
}
