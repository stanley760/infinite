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
    
    # 使用关系型数据库记录事件追踪
    type: rdb
    storage:
      datasource:
        url: jdbc:mysql://localhost:3306/job_log
        username: admin
        password: secret
    # 使用日志文件记录事件追踪
    # type: log
```
#### OPTIONAL: 使用 RDB 方式进行事件追踪，需要在数据库中创建相应的表
```mysql
-- 创建作业执行事件表
CREATE TABLE IF NOT EXISTS `JOB_EXECUTION_LOG` (
  `id` VARCHAR(40) NOT NULL,
  `job_name` VARCHAR(100) NOT NULL,
  `task_id` VARCHAR(255) NOT NULL,
  `hostname` VARCHAR(255) NOT NULL,
  `ip` VARCHAR(50) NOT NULL,
  `sharding_item` INT NOT NULL,
  `execution_source` VARCHAR(20) NOT NULL,
  `failure_cause` VARCHAR(4000) NULL,
  `is_success` INT NOT NULL,
  `start_time` TIMESTAMP NOT NULL,
  `complete_time` TIMESTAMP NULL,
  PRIMARY KEY (`id`)
);

-- 创建作业状态追踪表
CREATE TABLE IF NOT EXISTS `JOB_STATUS_TRACE_LOG` (
  `id` VARCHAR(40) NOT NULL,
  `job_name` VARCHAR(100) NOT NULL,
  `original_task_id` VARCHAR(255) NOT NULL,
  `task_id` VARCHAR(255) NOT NULL,
  `slave_id` VARCHAR(50) NOT NULL,
  `source` VARCHAR(50) NOT NULL,
  `execution_type` VARCHAR(20) NOT NULL,
  `sharding_item` VARCHAR(100) NOT NULL,
  `state` VARCHAR(20) NOT NULL,
  `message` VARCHAR(4000) NULL,
  `creation_time` TIMESTAMP NULL,
  PRIMARY KEY (`id`)
);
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
     address: http://127.0.0.1:8080/xxl-job-admin
  accesstoken: default_token
  executor:
    appname: job-executor-sample-simple
    ip: 127.0.0.1
    port: 9999
    logpath: /data/applogs/xxl-job/jobhandler
    logrententiondays: 30
```
#### 2.2.2 添加注解

> xxl-job-core 3.x 移除了 `ReturnT`、`ShardingUtil`、`XxlJobLogger`，统一使用 `XxlJobHelper`：
> - 返回值由 `ReturnT` 改为 `void`，执行结果通过 `XxlJobHelper.handleSuccess()` / `handleFail(msg)` 设置
> - 任务参数不再通过方法入参注入，改用 `XxlJobHelper.getJobParam()` 获取
> - 日志改用 `XxlJobHelper.log(...)`，分片改用 `XxlJobHelper.getShardIndex()` / `getShardTotal()`

```java
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class OrderJob {

    /**
     * bean mode
     */
    @XxlJob("orderJobHandler")
    public void orderJobHandler() {
        String param = XxlJobHelper.getJobParam();
        // 任务逻辑
        XxlJobHelper.handleSuccess();
    }

    /**
     * broadcast mode
     */
    @XxlJob("orderJobHandlerBroadcast")
    public void orderJobHandlerBroadcast() {
        int index = XxlJobHelper.getShardIndex();
        int total = XxlJobHelper.getShardTotal();
        XxlJobHelper.log("分片参数：当前分片序号 = {}, 总分片数 = {}", index, total);
        for (int i = 0; i < total; i++) {
            if (i == index) {
                XxlJobHelper.log("第 {} 片, 命中分片开始处理", i);
            } else {
                XxlJobHelper.log("第 {} 片, 忽略", i);
            }
        }
        XxlJobHelper.handleSuccess();
    }

    /**
     * lifecycle mode
     */
    @XxlJob(value = "demoJobHandler2", init = "init", destroy = "destroy")
    public void demoJobHandler2() {
        XxlJobHelper.log("XXL-JOB, Hello World.");
        XxlJobHelper.handleSuccess();
    }

    /**
     * 失败示例：标记任务失败并记录异常
     */
    @XxlJob("orderJobFailHandler")
    public void orderJobFailHandler() {
        try {
            // 任务逻辑
            XxlJobHelper.handleSuccess();
        } catch (Exception e) {
            XxlJobHelper.log(e);
            XxlJobHelper.handleFail("任务执行失败: " + e.getMessage());
        }
    }

    public void init() {
        log.info("init");
    }

    public void destroy() {
        log.info("destroy");
    }
}
```
### 2.3 使用api手动触发指定任务执行

接口路径为 `/xxlJob/handle/{name}/{params}`，`name` 为 `@XxlJob` 标注的 handler 名称，`params` 为任务参数（必填，无参数时传任意占位值）。

```
GET http://localhost:8080/xxlJob/handle/testJob/param
```