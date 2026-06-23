package io.adana.infinite.framework.common.utils.system;

/**
 * @author ywb
 * @description: system utils class
 * @date 2025-02-26 12:46
 * @version 1.0
 */
public class SystemUtil {

    private SystemUtil() {}

    /**
     * 判断是否为window系统
     *
     * @return true: window系统; false: 非window系统
     */
    public static boolean isWinOs() {
        String os = System.getProperty("os.name");
        if (os.toLowerCase().startsWith("win")) {
            return true;
        }

        return false;
    }

    /**
     * 获取用户当前工作目录
     *
     * @return 当前工作目录路径
     */
    public static String getUserCurrentDir() {
        return System.getProperty("user.dir");
    }

    public static boolean isContainerEnvironment() {
        // 检查常见的容器环境变量
        String containerEnv = System.getenv("container");
        if (containerEnv != null && !containerEnv.isEmpty()) {
            return true;
        }

        // 检查 Docker 环境
        String dockerEnv = System.getenv("DOCKER");
        if (dockerEnv != null && !dockerEnv.isEmpty()) {
            return true;
        }

        // 检查 Kubernetes 环境
        String k8sEnv = System.getenv("KUBERNETES_SERVICE_HOST");
        if (k8sEnv != null && !k8sEnv.isEmpty()) {
            return true;
        }

        return false;
    }
}
