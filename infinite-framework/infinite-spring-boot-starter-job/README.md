# infinite-spring-boot-starter-job 使用指南

## 1. 引入依赖
```xml
<dependency>
    <groupId>io.adana</groupId>
    <artifactId>infinite-spring-boot-starter-job</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

## 2. 配置elastic-job 还是 xxl-job


### 2.1 elastic-job
#### 2.1.1 配置
```yml
elastic:
  job:
    zk-server-node: 127.0.0.1:2181,192.168.1.1:2182,192.168.2.1:2183
    zk-server-namespace: elastic-job-ns
    # 重试相关配置
    base-sleep-time-mills: 5000
    max-sleep-time-mills: 5000
    max-retries: 5

    # 连接超时配置
    session-timeout-mills: 60000
    connect-timeout-mills: 15000

    # 分布式监听器配置
    started-timeout-mills: 60000
    completed-timeout-mills: 60000

    # ZooKeeper认证令牌（可选）
    digest: "username:password"

```
#### 2.1.2 添加注解
```java
import org.apache.shardingsphere.elasticjob.simple.job.SimpleJob;

@InfiniteElasticJob(cron = "0/5 * * * * ?", jobName = "testJob", description = "测试任务")
public class TestJob implements SimpleJob {

}
```
### 2.2 xxl-job
#### 2.2.1 配置yml
```yml
xxl-job:
  admin:    
     addresses: http://127.0.0.1:8080/xxl-job-admin
  accesstoken: default_token
  executor:
    appname: job-executor-sample-simple
    ip: 127.0.0.1
    port: 9999
    logpath: /data/applogs/xxl-job/jobhandler
    logretentiondays: 30
```
#### 2.2.2 添加注解

```java
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.util.ShardingUtil;
import com.xxl.job.core.log.XxlJobLogger;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class OrderJob {

    /**
     * bean mode 
     * @param param job参数，可空
     * @return 执行结果
     */
    @XxlJob("orderJobHandler")
    public ReturnT<String> orderJobHandler(String param) {
        // 任务逻辑
        return ReturnT.SUCCESS;
    }

    /**
     * broadcast mode
     */
    @XxlJob("orderJobHandlerBroadcast")
    public ReturnT<String> orderJobHandlerBroadcast() {
        ShardingUtil.ShardingVO shardingVO = ShardingUtil.getShardingVo();
        XxlJobLogger.log("分片参数：当前分片序号 = {}, 总分片数 = {}", shardingVO.getIndex(), shardingVO.getTotal());
        for (int i = 0; i < shardingVO.getTotal(); i++) {
            if (i == shardingVO.getIndex()) {
                XxlJobLogger.log("第 {} 片, 命中分片开始处理", i);
            } else {
                XxlJobLogger.log("第 {} 片, 忽略", i);
            }
        }

        return ReturnT.SUCCESS;
    }

    /**
     * lifecycle mode 
     */
    @XxlJob(value = "demoJobHandler2", init = "init", destroy = "destroy")
    public ReturnT<String> demoJobHandler2(String param) throws Exception {
        XxlJobLogger.log("XXL-JOB, Hello World.");
        return ReturnT.SUCCESS;
    }

    public void init() {
        log.info("init");
    }

    public void destroy() {
        log.info("destory");
    }
}
```
### 2.3 使用api手动触发指定任务执行

```
GET http://localhost:8080/xxlJob/handle/testJob/
```