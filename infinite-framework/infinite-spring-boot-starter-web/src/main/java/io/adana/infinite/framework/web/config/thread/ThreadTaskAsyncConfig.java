package io.adana.infinite.framework.web.config.thread;

import com.alibaba.ttl.TtlRunnable;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * TODO 借鉴参考动态修改线程池参数来修改现有线程池配置
 *
 * @author sakura
 * @version 1.0
 * @date 2020/12/7 17:20
 */
@AutoConfiguration
@EnableAsync
public class ThreadTaskAsyncConfig implements AsyncConfigurer {

    // TODO 改用infinite-spring-boot-starter-dtp引入
    //    @Bean(name = "asyncExecutor")
    //    @Override
    //    public Executor getAsyncExecutor() {
    //        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
    //        // 线程核心数量
    //        executor.setCorePoolSize(2);
    //        // 最大线程数
    //        executor.setMaxPoolSize(8);
    //        // 队列大小
    //        executor.setQueueCapacity(10);
    //        executor.setAwaitTerminationSeconds(60);
    //        // 允许核心线程超时
    //        executor.setAllowCoreThreadTimeOut(true);
    //        // 线程池前缀名
    //        executor.setThreadNamePrefix("async-service-");
    //        // 拒绝策略
    //        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
    //        // 初始化
    //        executor.initialize();
    //        return executor;
    //    }

    @Bean
    public BeanPostProcessor threadPoolTaskExecutorBeanPostProcessor() {
        return new BeanPostProcessor() {

            @Override
            @SuppressWarnings("PatternVariableCanBeUsed")
            public Object postProcessBeforeInitialization(Object bean, String beanName)
                    throws BeansException {
                // 处理 ThreadPoolTaskExecutor
                if (bean instanceof ThreadPoolTaskExecutor) {
                    ThreadPoolTaskExecutor executor = (ThreadPoolTaskExecutor) bean;
                    executor.setTaskDecorator(TtlRunnable::get);
                    return executor;
                }
                // 处理 SimpleAsyncTaskExecutor
                // 参考 https://t.zsxq.com/CBoks 增加
                if (bean instanceof SimpleAsyncTaskExecutor) {
                    SimpleAsyncTaskExecutor executor = (SimpleAsyncTaskExecutor) bean;
                    executor.setTaskDecorator(TtlRunnable::get);
                    return executor;
                }
                return bean;
            }
        };
    }
}
