package io.adana.infinite.framework.common.utils;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * @author stanley
 * @version 1.0
 * @description
 * @date 2026-06-26 17:10
 */
public class LocalDateTimeUtil {

    public static final DateTimeFormatter NORM_DATETIME_MS_FORMATTER =
            createFormatter("yyyy-MM-dd HH:mm:ss.SSS");

    public static LocalDateTime beginOfDay(LocalDateTime dateTime) {
        return dateTime.toLocalDate().atStartOfDay();
    }

    /** 获取一天结束 */
    public static LocalDateTime endOfDay(LocalDateTime dateTime) {
        return dateTime.toLocalDate().atTime(LocalTime.MAX);
    }

    /** 转毫秒时间戳 */
    public static long toEpochMilli(LocalDateTime dateTime) {
        return dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    /** 从毫秒时间戳转为 LocalDateTime */
    public static LocalDateTime ofEpochMilli(long epochMilli) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMilli), ZoneId.systemDefault());
    }

    /** 判断时间是否在区间内 */
    public static boolean isIn(LocalDateTime time, LocalDateTime startTime, LocalDateTime endTime) {
        return !time.isBefore(startTime) && !time.isAfter(endTime);
    }

    /** 判断两个时间区间是否重叠 */
    public static boolean isOverlap(
            LocalDateTime start1, LocalDateTime end1, LocalDateTime start2, LocalDateTime end2) {
        return !end1.isBefore(start2) && !start1.isAfter(end2);
    }

    public static String format(LocalDateTime time, DateTimeFormatter formatter) {
        return formatter.format(time);
    }

    public static String format(LocalDateTime time, final String pattern) {
        return createFormatter(pattern).format(time);
    }

    public static DateTimeFormatter createFormatter(String pattern) {
        return DateTimeFormatter.ofPattern(pattern, Locale.getDefault())
                .withZone(ZoneId.systemDefault());
    }
}
