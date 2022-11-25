package io.adana.infinite.security;

import com.alibaba.cloud.nacos.NacosConfigProperties;

import java.util.ArrayList;
import java.util.List;

public class StreamMapTest {
    public static void main(String[] args) {
        List<NacosConfigProperties.Config> configList = new ArrayList<>();
        NacosConfigProperties.Config config = new NacosConfigProperties.Config();
        config.setDataId("microservice.yml");
            config.setGroup("test");
            config.setRefresh(true);
            configList.add(config);
        System.out.println(configList.toString());
    }
}
