package io.adana.infinite.infrabase.biz.domain.model.valueobject;

/**
 * 结果信息值对象
 *
 * <p>封装请求执行的结果：结果码和结果提示。 二者描述"操作结果如何"，在排错和审计中作为关键信息。
 *
 * @author stanley
 */
public record ResultInfo(
        /** 结果码 */
        Integer resultCode,
        /** 结果提示 */
        String resultMsg) {

    /** {@link #resultMsg} 的最大长度 */
    public static final int RESULT_MSG_MAX_LENGTH = 512;

    public ResultInfo {
        if (resultCode == null) {
            throw new IllegalArgumentException("结果码不能为空");
        }
        if (resultMsg != null && resultMsg.length() > RESULT_MSG_MAX_LENGTH) {
            throw new IllegalArgumentException("结果提示长度不能超过 " + RESULT_MSG_MAX_LENGTH + " 字符");
        }
    }
}
