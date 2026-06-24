package io.adana.infinite.framework.cache.util;

import io.adana.infinite.framework.cache.config.CacheAnnotationConfig;
import io.adana.infinite.framework.cache.config.CacheExtendAnnotationConfig;
import io.adana.infinite.framework.cache.config.CacheUpdateAnnotationConfig;
import io.adana.infinite.framework.cache.context.CacheInvokeContext;
import io.adana.infinite.framework.cache.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.support.expression.ExpressionEvaluator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author stanley
 * @description:
 * @date 2025-06-19 11:24
 * @version 1.0
 */
public class ExpressionUtil {

    public static Object EVAL_FAILED = new Object();

    private static final Logger logger = LoggerFactory.getLogger(ExpressionUtil.class);

    public static boolean evaluateCondition(
            CacheInvokeContext<?, ?> context, CacheAnnotationConfig<?, ?> config) {
        try {
            if (config.getConditionEvaluator() == null) {
                initializeConditionEvaluator(config);
            }
            return config.getConditionEvaluator().apply(context);
        } catch (Exception e) {
            logger.error(
                    "Error evaluating condition for {}: {}",
                    context.getMethod(),
                    e.getMessage(),
                    e);
            return true;
        }
    }

    public static boolean evaluatePostCondition(
            CacheInvokeContext<?, ?> context, CacheExtendAnnotationConfig<?, ?> cac) {

        try {
            if (cac.getPostConditionEvaluator() == null) {
                initializePostConditionEvaluator(cac);
            }
            return cac.getPostConditionEvaluator().apply(context);
        } catch (Exception e) {
            logger.error(
                    "error occurs when eval postCondition \"{}\" in {}:{}",
                    cac.getPostCondition(),
                    context.getMethod(),
                    e.getMessage(),
                    e);
            return false;
        }
    }

    public static Object evaluateKey(
            CacheInvokeContext<?, ?> context, CacheAnnotationConfig<?, ?> config) {
        try {
            if (config.getKeyEvaluator() == null) {
                initializeKeyEvaluator(config);
            }
            return config.getKeyEvaluator().apply(context);
        } catch (Exception e) {
            logger.error("Error evaluating key for {}: {}", context.getMethod(), e.getMessage(), e);
            return null;
        }
    }

    public static Object evaluateValue(
            CacheInvokeContext<?, ?> context, CacheUpdateAnnotationConfig<?, ?> config) {
        try {
            if (config.getValueEvaluator() == null) {
                initializeValueEvaluator(config);
            }
            return config.getValueEvaluator().apply(context);
        } catch (Exception e) {
            logger.error(
                    "Error evaluating value for {}: {}", context.getMethod(), e.getMessage(), e);
            return ExpressionUtil.EVAL_FAILED;
        }
    }

    private static void initializePostConditionEvaluator(CacheExtendAnnotationConfig<?, ?> cac) {
        String postCondition = cac.getPostCondition();
        if (CacheConstant.isUndefined(postCondition)) {
            cac.setPostConditionEvaluator(o -> true);
        } else {
            ExpressionEvaluator e = new ExpressionEvaluator(postCondition, cac.getDefineMethod());
            cac.setPostConditionEvaluator((o) -> (Boolean) e.apply(o));
        }
    }

    private static void initializeConditionEvaluator(CacheAnnotationConfig<?, ?> config) {
        String condition = config.getCondition();
        if (CacheConstant.isUndefined(condition)) {
            config.setConditionEvaluator(o -> true);
        } else {
            ExpressionEvaluator evaluator =
                    new ExpressionEvaluator(condition, config.getDefineMethod());
            config.setConditionEvaluator(o -> (Boolean) evaluator.apply(o));
        }
    }

    private static void initializeKeyEvaluator(CacheAnnotationConfig<?, ?> cac) {
        String keyScript = cac.getKey();
        if (cac.getKeyEvaluator() == null) {
            if (CacheConstant.isUndefined(keyScript)) {
                cac.setKeyEvaluator(
                        o -> {
                            CacheInvokeContext<?, ?> c = (CacheInvokeContext<?, ?>) o;
                            return c.getArgs() == null || c.getArgs().length == 0
                                    ? "_$CACHE_NULL_KEY$_"
                                    : c.getArgs();
                        });
            } else {
                ExpressionEvaluator e = new ExpressionEvaluator(keyScript, cac.getDefineMethod());
                cac.setKeyEvaluator(e);
            }
        }
    }

    private static void initializeValueEvaluator(CacheAnnotationConfig<?, ?> config) {}
}
