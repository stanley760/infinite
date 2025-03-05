package io.adana.infinite.framework.job.xxl;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author sakura
 * @date 2023-05-14 16:42
 */
@Data
@ConfigurationProperties(prefix = "infinite.xxl-job")
public class XxlJobProperties implements Serializable {

    @Serial
    private static final long serialVersionUID = 595695575090479637L;

    @Value("${xxl-job.admin.address}")
    private String adminAddress;

    @Value("${xxl-job.accesstoken}")
    private String accessToken;

    @Value("${xxl-job.executor.appname}")
    private String appName;

    @Value("${xxl-job.executor.ip}")
    private String ip;

    @Value("${xxl-job.executor.port}")
    private int port;

    @Value("${xxl-job.executor.logpath}")
    private String logPath;

    @Value("${xxl-job.executor.logrententiondays}")
    private int logRetentionDays;
}
