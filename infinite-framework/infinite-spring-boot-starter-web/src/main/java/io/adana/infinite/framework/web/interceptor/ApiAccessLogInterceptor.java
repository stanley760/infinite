package io.adana.infinite.framework.web.interceptor;

import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.common.utils.ServletUtil;
import io.adana.infinite.framework.web.utils.SpringEnvUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StopWatch;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * API 访问日志 Interceptor
 *
 * <p>目的：在非 prod 环境时，打印 request 和 response 两条日志到日志文件（控制台）中。
 *
 * @author ss
 */
@Slf4j
public class ApiAccessLogInterceptor implements HandlerInterceptor {

    public static final String ATTRIBUTE_HANDLER_METHOD = "HANDLER_METHOD";

    private static final String ATTRIBUTE_STOP_WATCH = "ApiAccessLogInterceptor.StopWatch";

    @Override
    public boolean preHandle(
            HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 记录 HandlerMethod，提供给 ApiAccessLogFilter 使用
        HandlerMethod handlerMethod =
                handler instanceof HandlerMethod ? (HandlerMethod) handler : null;
        if (handlerMethod != null) {
            request.setAttribute(ATTRIBUTE_HANDLER_METHOD, handlerMethod);
        }

        // 打印 request 日志
        if (!Strings.CI.equals(SpringEnvUtil.getActiveProfile(), "prod")) {
            Map<String, String> queryString = ServletUtil.getParamMap(request);
            String requestBody =
                    ServletUtil.isJsonRequest(request) ? ServletUtil.getBody(request) : null;
            if (CollectionUtils.isEmpty(queryString) && StringUtils.isEmpty(requestBody)) {
                log.info("[preHandle][开始请求 URL({}) 无参数]", request.getRequestURI());
            } else {
                log.info(
                        "[preHandle][开始请求 URL({}) 参数({})]",
                        request.getRequestURI(),
                        Objects.toString(requestBody, queryString.toString()));
            }
            // 计时
            StopWatch stopWatch = new StopWatch();
            stopWatch.start();
            request.setAttribute(ATTRIBUTE_STOP_WATCH, stopWatch);
            // 打印 Controller 路径
            printHandlerMethodPosition(handlerMethod);
        }
        return true;
    }

    @Override
    public void afterCompletion(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler,
            Exception ex) {
        // 打印 response 日志
        if (!Strings.CI.equals(SpringEnvUtil.getActiveProfile(), "prod")) {
            StopWatch stopWatch = (StopWatch) request.getAttribute(ATTRIBUTE_STOP_WATCH);
            stopWatch.stop();
            log.info(
                    "[afterCompletion][完成请求 URL({}) 耗时({} ms)]",
                    request.getRequestURI(),
                    stopWatch.getTotalTimeMillis());
        }
    }

    /** 打印 Controller 方法路径 */
    private void printHandlerMethodPosition(HandlerMethod handlerMethod) {
        if (handlerMethod == null) {
            return;
        }
        Method method = handlerMethod.getMethod();
        Class<?> clazz = method.getDeclaringClass();
        try {
            // 1. 获取该类编译后所在的目录路径 (例如: /your-project/target/classes)
            Path classPath =
                    Paths.get(clazz.getProtectionDomain().getCodeSource().getLocation().toURI());

            // 2. 智能推导源码目录：将最后一部分 (target/classes) 替换为 src/main/java
            // resolveSibling 是跨平台的，会自动处理 / 和 \ 的差异
            Path srcMainJavaPath = classPath.resolveSibling("src").resolve("main").resolve("java");

            // 3. 构建类的相对路径 (例如: com/example/MyClass.java)
            String relativePath =
                    clazz.getName().replace('.', java.io.File.separatorChar) + ".java";
            Path javaFilePath = srcMainJavaPath.resolve(relativePath);

            // 4. (防御性编程) 校验文件是否存在，避免静默失败
            if (!Files.exists(javaFilePath)) {
                throw new ServerException(
                        "未找到源码文件，请确认是否在本地开发环境运行。预期路径: " + javaFilePath.toAbsolutePath());
            }

            // 5. 使用 JDK 原生 API 读取 UTF-8 编码的所有行 (完美替代 FileUtil.readUtf8Lines)
            List<String> clazzContents = Files.readAllLines(javaFilePath, StandardCharsets.UTF_8);
            Optional<Integer> lineNumber =
                    IntStream.range(0, clazzContents.size())
                            .filter(
                                    i ->
                                            clazzContents
                                                    .get(i)
                                                    .contains(" " + method.getName() + "("))
                            .mapToObj(i -> i + 1)
                            .findFirst();
            if (lineNumber.isEmpty()) {
                return;
            }
            // 打印结果
            log.info(
                    "\tController 方法路径{}({}}.java:{}})\n",
                    clazz.getName(),
                    clazz.getSimpleName(),
                    lineNumber.get());
        } catch (Exception e) {
            // 忽略异常。原因：仅仅打印，非重要逻辑
            log.error("打印controller发生了异常: {}", e.getMessage());
        }
    }
}
