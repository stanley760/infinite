package io.adana.infinite.framework.common.utils;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

/**
 * DFA（确定有限状态自动机）敏感词过滤工具
 *
 * <p>原理：将敏感词库构建为字典树(Trie)，对文本只需扫描一次即可完成所有词的匹配， 时间复杂度 O(n)，n 为文本长度，与词库大小无关。
 *
 * <p>使用方式： DfaSensitivewordUtil filter = new DfaSensitivewordUtil();
 * filter.loadKeywords(Arrays.asList("法轮", "法轮功", "台独")); boolean hit =
 * filter.containsSensitiveWord("反对法轮功行为"); // true Set<String> words =
 * filter.findSensitiveWords("反对法轮功行为"); // ["法轮", "法轮功"]
 *
 * @author stanley
 * @version 1.0
 * @date 2026-07-28 10:47
 */
@Slf4j
public class DfaSensitivewordUtil {

    /**
     * 字典树根节点 key: 字符 value: 子节点Map（即下一个字符的转移表）
     *
     * <p>约定：如果子节点Map中包含 key="isEnd" 且值为 true，表示从根到该节点的路径是一个完整的敏感词 实际实现：用特殊的 IS_END 标记key
     */
    private final Map<Character, Object> rootNode = new HashMap<>();

    /** 敏感词数量 -- GETTER -- 获取当前词库大小 */
    @Getter private volatile int keywordCount = 0;

    /** 标记节点是否为词尾的key（使用最小不可见字符，避免与正常字符冲突） */
    private static final String IS_END = "isEnd";

    // ==================== 词库加载 ====================

    /**
     * 加载敏感词库（全量替换）
     *
     * @param keywords 敏感词列表
     */
    public void loadKeywords(Set<String> keywords) {
        if (keywords == null || keywords.isEmpty()) {
            return;
        }
        // 清空旧字典树
        rootNode.clear();
        for (String keyword : keywords) {
            addKeyword(keyword);
        }
        keywordCount = keywords.size();
        log.info("DFA敏感词库加载完成，词库大小: {}", keywordCount);
    }

    /**
     * 追加单个敏感词
     *
     * @param keyword 敏感词
     */
    @SuppressWarnings("unchecked")
    public void addKeyword(String keyword) {
        if (StringUtils.isBlank(keyword)) {
            return;
        }
        // 去除首尾空白
        keyword = keyword.trim();
        Map<Character, Object> currentNode = rootNode;
        for (int i = 0; i < keyword.length(); i++) {
            char ch = keyword.charAt(i);
            // 如果当前字符不在字典树中，新增节点
            Object nextObj = currentNode.get(ch);
            if (nextObj == null) {
                Map<Character, Object> newNode = new HashMap<>();
                currentNode.put(ch, newNode);
                currentNode = newNode;
            } else {
                // 已存在，沿树向下走
                currentNode = (Map<Character, Object>) nextObj;
            }
        }
        // 标记词尾
        currentNode.put(null, IS_END);
        keywordCount++;
    }

    // ==================== 匹配检测 ====================

    /**
     * 判断文本是否包含敏感词（最常用，命中即返回，性能最优）
     *
     * @param text 待检测文本
     * @return true=包含敏感词
     */
    public boolean containsSensitiveWord(String text) {
        if (StringUtils.isBlank(text) || rootNode.isEmpty()) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            int matchLen = checkNode(text, i);
            if (matchLen > 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * 查找文本中所有命中的敏感词
     *
     * @param text 待检测文本
     * @return 命中的敏感词集合（去重）
     */
    public Set<String> findSensitiveWords(String text) {
        Set<String> result = new HashSet<>();
        if (StringUtils.isBlank(text) || rootNode.isEmpty()) {
            return result;
        }
        for (int i = 0; i < text.length(); i++) {
            int matchLen = checkNode(text, i);
            if (matchLen > 0) {
                result.add(text.substring(i, i + matchLen));
            }
        }
        return result;
    }

    /**
     * 替换文本中的敏感词为指定字符（如 ***）
     *
     * @param text 原始文本
     * @param replaceChar 替换字符，如 '*'
     * @return 替换后的文本
     */
    public String replaceSensitiveWords(String text, char replaceChar) {
        if (StringUtils.isBlank(text) || rootNode.isEmpty()) {
            return text;
        }
        StringBuilder sb = new StringBuilder(text);
        for (int i = 0; i < text.length(); i++) {
            int matchLen = checkNode(text, i);
            if (matchLen > 0) {
                for (int j = i; j < i + matchLen; j++) {
                    sb.setCharAt(j, replaceChar);
                }
                // 跳过已匹配的部分
                i += matchLen - 1;
            }
        }
        return sb.toString();
    }

    /**
     * 从指定位置开始，沿字典树匹配，返回匹配到的敏感词长度 返回 0 表示未命中，>0 表示命中的词长
     *
     * @param text 文本
     * @param begin 起始位置
     * @return 匹配到的敏感词长度（优先返回最长匹配）
     */
    @SuppressWarnings("unchecked")
    private int checkNode(String text, int begin) {
        Map<Character, Object> currentNode = rootNode;
        int matchLen = 0;
        // 记录最长匹配长度
        int wordLen = 0;

        for (int i = begin; i < text.length(); i++) {
            char ch = text.charAt(i);
            Object nextObj = currentNode.get(ch);
            if (nextObj == null) {
                // 当前字符不在树中，匹配结束
                break;
            }
            currentNode = (Map<Character, Object>) nextObj;
            matchLen++;
            // 检查是否为词尾（isEnd标记）
            if (currentNode.containsKey(null)) {
                // 记录匹配长度，继续尝试更长匹配
                wordLen = matchLen;
            }
        }
        // 返回最长匹配（贪心策略：优先匹配最长的敏感词）
        return wordLen;
    }

    // ==================== 辅助方法 ====================

    /** 词库是否为空 */
    public boolean isEmpty() {
        return rootNode.isEmpty();
    }
}
