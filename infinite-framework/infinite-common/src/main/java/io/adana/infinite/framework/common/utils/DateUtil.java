package io.adana.infinite.framework.common.utils;

import java.sql.Timestamp;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

/**
 * 日期处理
 *
 * @author sakura
 * @date 2020/2/11 12:53:33
 */
public class DateUtil {
    /** 时间格式(yyyy-MM-dd) */
    public static final String DATE_PATTERN = "yyyy-MM-dd";

    /** 时间格式(yyyy-MM-dd HH:mm:ss) */
    public static final String DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    /** 锁对象 */
    private static final Object LOCK_OBJ = new Object();

    /** 存放不同的日期模板格式的sdf的Map */
    private static final Map<String, ThreadLocal<SimpleDateFormat>> SDF_MAP = new HashMap<>();

    private DateUtil() {}

    /**
     * 日期格式化 日期格式为：yyyy-MM-dd
     *
     * @param date 日期
     * @return 返回yyyy-MM-dd格式日期
     */
    public static String formatDate(Date date) {
        return format(date, DATE_PATTERN);
    }

    /**
     * 日期格式化 日期格式为：yyyy-MM-dd HH:mm:ss
     *
     * @param date 日期
     * @return 返回yyyy-MM-dd HH:mm:ss格式日期
     */
    public static String formatDateTime(Date date) {
        return format(date, DATE_TIME_PATTERN);
    }

    /**
     * 日期字符串转日期对象 日期格式为：yyyy-MM-dd
     *
     * @param date 字符串
     * @return {@link Date}
     * @throws ParseException parse引发异常抛出
     */
    public static Date parseToDate(String date) throws ParseException {
        return parse(date, DATE_PATTERN);
    }

    /**
     * 日期字符串转日期对象 日期格式为：yyyy-MM-dd HH:mm:ss
     *
     * @param date 日期字符串
     * @return {@link Date}
     * @throws ParseException
     */
    public static Date parseToDateTime(String date) throws ParseException {
        return parse(date, DATE_TIME_PATTERN);
    }

    /**
     * 日期指定格式化转为字符串
     *
     * @param date 日期
     * @param pattern 格式，如：DateUtils.DATE_TIME_PATTERN
     * @return 返回yyyy-MM-dd格式日期
     */
    public static String format(Date date, String pattern) {
        return getSdf(pattern).format(date);
    }

    /**
     * 字符串转为指定格式化的日期 【SimpleDateFormat】
     *
     * @param date 日期字符串
     * @param pattern 格式，如：DateUtils.DATE_TIME_PATTERN
     * @return 返回yyyy-MM-dd格式日期
     */
    public static Date parse(String date, String pattern) throws ParseException {
        return getSdf(pattern).parse(date);
    }

    /**
     * 字符串转换成日期 【DateTimeFormat转化】
     *
     * @param strDate 日期字符串
     * @param pattern 日期的格式，如：DateUtils.DATE_TIME_PATTERN
     */
    public static Date stringToDate(String strDate, String pattern) throws ParseException {
        if (StringUtils.isBlank(strDate)) {
            return null;
        }

        SimpleDateFormat sdf = new SimpleDateFormat(pattern);
        return sdf.parse(strDate);
    }

    /**
     * 返回一个ThreadLocal的sdf,每个线程只会new一次sdf
     *
     * @param pattern date format
     * @return SimpleDateFormat
     */
    public static SimpleDateFormat getSdf(final String pattern) {
        ThreadLocal<SimpleDateFormat> tl = SDF_MAP.get(pattern);

        // 此处的双重判断和同步是为了防止sdfMap这个单例被多次put重复的sdf
        if (tl == null) {
            synchronized (LOCK_OBJ) {
                tl = SDF_MAP.get(pattern);
                if (tl == null) {
                    // 只有Map中还没有这个pattern的sdf才会生成新的sdf并放入map
                    // 这里是关键,使用ThreadLocal<SimpleDateFormat>替代原来直接new SimpleDateFormat
                    tl = ThreadLocal.withInitial(() -> new SimpleDateFormat(pattern));
                    SDF_MAP.put(pattern, tl);
                }
            }
        }

        return tl.get();
    }

    /**
     * the function is which the object localDate convert to date.
     *
     * @param localDate the param's object is LocalDate.
     * @return {@link Date}
     */
    public static Date covertToDate(java.time.LocalDate localDate) {
        return Date.from(localDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    /**
     * the different point that is the param's type which is localDateTime with the previous method.
     *
     * @param localDateTime the input param's type.
     * @return {@link Date}
     */
    public static Date covertToDate(LocalDateTime localDateTime) {
        return Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant());
    }

    /**
     * the object of date convert to the object of localDate.
     *
     * @param date the input param which is Date.
     * @return {@link java.time.LocalDate}
     */
    public static java.time.LocalDate covertToLocalDate(Date date) {
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    /**
     * the covertor turns java.util.Date to java.time.LocalDateTime.
     *
     * @param date the input param
     * @return {@link LocalDateTime}
     */
    public static LocalDateTime covertToLocalDateTime(Date date) {
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    /**
     * the convert turns java.time.LocalDate to java.time.LocalDateTime.
     *
     * @param localDate the param's type is LocalDate.
     * @return {@link LocalDateTime}
     */
    public static LocalDateTime covertToLocalDateTime(java.time.LocalDate localDate) {
        return localDate.atStartOfDay();
    }

    public static Integer getCurrentTimeStamp() {
        Timestamp ts = new Timestamp(new Date().getTime());

        return (int) ((ts.getTime()) / 1000);
    }

    public static boolean isExpired(LocalDateTime time) {
        LocalDateTime now = LocalDateTime.now();
        return now.isAfter(time);
    }
}
