package io.adana.infinite.common.center.nacos.util;

import io.adana.infinite.common.center.nacos.domain.SymbolConstant;
import org.apache.commons.lang3.StringUtils;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.util.*;

/**
 * @author sakura
 * @date 2022-11-08 16:00
 */
@SuppressWarnings("unchecked")
public class DocumentUtil {

    private DocumentUtil() {
    }


    /**
     * return the struct of Map through the node list looping.
     *
     * @param nodeList  all childNodes of the Document.
     * @param map       return the data with the struct of map.
     * @param parentKey the parent key of the Document.
     */
    public static void parseNodeList(NodeList nodeList, Map<String, Object> map,
                                     String parentKey) {
        if (nodeList == null || nodeList.getLength() < 1) {
            return;
        }
        parentKey = parentKey == null ? "" : parentKey;
        for (int i = 0; i < nodeList.getLength(); i++) {
            Node node = nodeList.item(i);
            String value = node.getNodeValue();
            value = value == null ? "" : value.trim();
            String name = node.getNodeName();
            name = StringUtils.defaultString(name).trim();

            if (org.springframework.util.StringUtils.isEmpty(name)) {
                continue;
            }

            String key = org.springframework.util.StringUtils.isEmpty(parentKey) ? name : parentKey + SymbolConstant.SYMBOL_DOT + name;
            NamedNodeMap nodeMap = node.getAttributes();
            parseNodeAttr(nodeMap, map, key);
            if (node.getNodeType() == Node.ELEMENT_NODE && node.hasChildNodes()) {
                parseNodeList(node.getChildNodes(), map, key);
                continue;
            }
            if (value.length() < 1) {
                continue;
            }
            map.put(parentKey, value);
        }
    }

    /**
     * get all attrubtions to map
     *
     * @param nodeMap{@link org.w3c.dom.NamedNodeMap}
     * @param map           return the data with the struct Map.
     * @param parentKey     the parent key of the document.
     */
    public static void parseNodeAttr(NamedNodeMap nodeMap, Map<String, Object> map,
                                     String parentKey) {
        if (null == nodeMap || nodeMap.getLength() < 1) {
            return;
        }
        for (int i = 0; i < nodeMap.getLength(); i++) {
            Node node = nodeMap.item(i);
            if (null == node) {
                continue;
            }
            if (node.getNodeType() == Node.ATTRIBUTE_NODE) {
                if (org.springframework.util.StringUtils.isEmpty(node.getNodeName())) {
                    continue;
                }
                if (org.springframework.util.StringUtils.isEmpty(node.getNodeValue())) {
                    continue;
                }
                map.put(String.join(SymbolConstant.SYMBOL_DOT, parentKey, node.getNodeName()),
                        node.getNodeValue());
            }
        }
    }

    /**
     * the parser of the struct of map with map or list.
     *
     * @param result    the result with the struct of map
     * @param dataMap   the parameter
     * @param parentKey the parent key of the data.
     */
    public static void flattenedMap(Map<String, Object> result, Map<String, Object> dataMap,
                                    String parentKey) {
        Set<Map.Entry<String, Object>> entries = dataMap.entrySet();
        for (Iterator<Map.Entry<String, Object>> iterator = entries.iterator(); iterator
                .hasNext(); ) {
            Map.Entry<String, Object> entry = iterator.next();
            String key = entry.getKey();
            Object value = entry.getValue();

            String fullKey;
            if (org.springframework.util.StringUtils.isEmpty(parentKey)) {
                fullKey = key;
            } else {
                if (key.startsWith("[")) {
                    fullKey = parentKey.concat(key);
                } else {
                    fullKey = parentKey.concat(SymbolConstant.SYMBOL_DOT).concat(key);
                }
            }

            if (value instanceof Map) {
                Map<String, Object> map = (Map<String, Object>) value;
                flattenedMap(result, map, fullKey);
                continue;
            } else if (value instanceof Collection) {
                int count = 0;
                Collection<Object> collection = (Collection<Object>) value;
                for (Object object : collection) {
                    flattenedMap(result,
                            Collections.singletonMap("[" + (count++) + "]", object),
                            fullKey);
                }
                continue;
            }

            result.put(fullKey, value);
        }
    }

    /**
     * the function of which convert the file which suffix with properties to the struct of Map.
     *
     * @param properties the file of pattern
     * @return {@link Map}
     */
    public static Map<String, Object> propertiesToMap(Properties properties) {
        Map<String, Object> map = new HashMap<>(16);
        properties.forEach((key, value) -> {
            Object valueObj = properties.get(key);
            if (valueObj != null) {
                map.put((String) key, ((String) valueObj).trim());
            } else {
                map.put((String) key, null);
            }
        });
        return map;
    }
}
