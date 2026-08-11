package io.adana.infinite.infrabase.biz.domain.model.valueobject;

import java.time.LocalDateTime;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-08-11 9:18
 */
public record ExceptionInfo(
        // 异常发生时间
        LocalDateTime exceptionTime,
        // 异常名 {@link Throwable#getClass()} 的类全名
        String exceptionName,
        // 异常导致的消息
        String exceptionMessage,
        // 异常导致的根消息
        String exceptionRootCauseMessage,
        // 异常的栈轨迹 {@link org.apache.commons.lang3.exception.ExceptionUtils#getStackTrace(Throwable)}
        String exceptionStackTrace,
        // 异常发生的类全名 {@link StackTraceElement#getClassName()}
        String exceptionClassName,
        // 异常发生的类文件 {@link StackTraceElement#getFileName()}
        String exceptionFileName,
        // 异常发生的方法名 {@link StackTraceElement#getMethodName()}
        String exceptionMethodName,
        // 异常发生的方法所在行 {@link StackTraceElement#getLineNumber()}
        Integer exceptionLineNumber
        ) {
}
