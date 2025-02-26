package io.adana.infinite.framework.common.utils.system;

/**
 * @author ywb
 * @description: system utils class
 * @datetime 2025-02-26 12:46
 * @version: 1.0
 */
public class SystemUtil {

    private SystemUtil(){
    }

    /**
     * 判断是否为window系统
     * @return true: window系统; false: 非window系统
     */
    public static boolean isWinOs(){
        String os = System.getProperty("os.name");
        if(os.toLowerCase().startsWith("win")){
            return true;
        }

        return false;

    }

    /**
     * 获取用户当前工作目录
     * @return 当前工作目录路径
     */
    public static String getUserCurrentDir(){
        return System.getProperty("user.dir");
    }
}
