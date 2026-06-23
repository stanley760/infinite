package io.adana.infinite.framework.common.utils.file;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.yaml.snakeyaml.Yaml;

/**
 * @author stanley
 * @description: parase the type of yml file
 * @date 2025-02-27 16:50
 * @version 1.0
 */
public class YmlUtil {

    private YmlUtil() {}

    /** key:文件名索引 value:配置文件内容 */
    private static final Map<String, LinkedHashMap<String, Object>> YMLS = new HashMap<>();

    /** string:当前线程需要查询的文件名 */
    private static final ThreadLocal<String> NOW_FILE_NAME = new ThreadLocal<>();

    static {
        loadYml("application.yml");
    }

    /**
     * 加载配置文件
     *
     * @param fileName 文件名称
     */
    public static void loadYml(String fileName) {
        NOW_FILE_NAME.set(fileName);
        if (!YMLS.containsKey(fileName)) {
            YMLS.put(
                    fileName,
                    new Yaml()
                            .loadAs(
                                    YmlUtil.class.getResourceAsStream("/" + fileName),
                                    LinkedHashMap.class));
        }
    }

    public static Object getValue(String key) {
        // 首先将key进行拆分
        String[] keys = key.split("[.]");

        // 将配置文件进行复制
        Map ymlInfo = (Map) YMLS.get(NOW_FILE_NAME.get()).clone();
        for (int i = 0; i < keys.length; i++) {
            Object value = ymlInfo.get(keys[i]);
            if (i < keys.length - 1) {
                ymlInfo = (Map) value;
            } else if (value == null) {
                throw new RuntimeException("key is no found");
            } else {
                return value;
            }
        }

        return null;
    }

    public static Object getValue(String fileName, String key) {
        // 首先加载配置文件
        loadYml(fileName);
        return getValue(key);
    }
}
