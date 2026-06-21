package io.adana.infinite.framework.common.utils;

import org.apache.commons.lang3.StringUtils;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.http.HttpHeaders;

import java.net.InetAddress;
import java.util.Objects;
import java.util.UUID;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2026/06/21 23:41
 **/
public class EnvUtil {

    public static final String HOST_NAME_VALUE = "${HOSTNAME}";
    private static final String HEADER_TAG = "tag";

    public static String getTag(HttpHeaders headers) {
        String tag = headers.getFirst(HEADER_TAG);
        // 如果请求的是 "${HOSTNAME}"，则解析成对应的本地主机名
        // 目的：特殊逻辑，解决 IDEA Rest Client 不支持环境变量的读取，所以就服务器来做
        return Objects.equals(tag, HOST_NAME_VALUE) ? getHostName() : tag;
    }

    public static String getTag(ServiceInstance instance) {
        return instance.getMetadata().get(HEADER_TAG);
    }

    /**
     * 获取本机主机名，获取失败时回退到随机 UUID。
     */
    public static String getHostName() {
        try {
            String hostName = InetAddress.getLocalHost().getHostName();
            return StringUtils.defaultString(hostName);
        } catch (Exception e) {
            return UUID.randomUUID().toString().replace("-", "");
        }
    }

}
