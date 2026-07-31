package io.adana.infinite.framework.web.utils;

import io.adana.infinite.framework.common.domain.consts.SymbolConstant;
import io.adana.infinite.framework.common.utils.encrypted.Md5Util;
import java.io.*;
import java.math.BigInteger;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.security.MessageDigest;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * @author ywb
 * @date 2025-02-26 14:10
 * @version 1.0
 */
@Component
public class FileUtil {

    private static final Logger log = LoggerFactory.getLogger(FileUtil.class);

    private FileUtil() {}

    public static String trimDiagonal(String path) {

        int start;
        int end;
        boolean existHeadDiagonal = path.startsWith(SymbolConstant.SYMBOL_FORWARDSLASH);
        boolean existTailDiagonal = path.endsWith(SymbolConstant.SYMBOL_FORWARDSLASH);
        if (existHeadDiagonal && existTailDiagonal) {
            start = Strings.CI.indexOf(path, SymbolConstant.SYMBOL_FORWARDSLASH, 0) + 1;
            end = Strings.CI.lastIndexOf(path, SymbolConstant.SYMBOL_FORWARDSLASH);
            return StringUtils.substring(path, start, end);
        } else if (existHeadDiagonal) {
            start = Strings.CI.indexOf(path, SymbolConstant.SYMBOL_FORWARDSLASH, 0) + 1;
            return StringUtils.substring(path, start);
        } else if (existTailDiagonal) {
            end = Strings.CI.lastIndexOf(path, SymbolConstant.SYMBOL_FORWARDSLASH);
            return StringUtils.substring(path, 0, end);
        }
        return path;
    }

    /**
     * 在MappedByteBuffer释放后再对它进行读操作的话就会引发jvm crash， 在并发情况下很容易发生 正在释放时另一个线程正开始读取，于是crash就发生了。
     * 所以为了系统稳定性释放前一般需要检 查是否还有线程在读或写
     */
    public static void freedMappedByteBuffer(final MappedByteBuffer mappedByteBuffer) {

        try {
            if (mappedByteBuffer == null) {
                return;
            }

            mappedByteBuffer.force();
            try {
                Class<?> directBufferClass = Class.forName("sun.nio.ch.DirectBuffer");
                if (directBufferClass.isInstance(mappedByteBuffer)) {
                    // Java 9+ 使用 DirectBuffer.cleaner().clean()
                    java.lang.reflect.Method cleanerMethod = directBufferClass.getMethod("cleaner");
                    Object cleaner = cleanerMethod.invoke(mappedByteBuffer);
                    if (cleaner != null) {
                        // Cleaner 类在不同 JDK 版本中的位置可能不同
                        try {
                            java.lang.reflect.Method cleanMethod =
                                    cleaner.getClass().getMethod("clean");
                            cleanMethod.invoke(cleaner);
                        } catch (NoSuchMethodException e) {
                            log.warn("Cleaner.clean() method not found, skipping manual cleanup");
                        }
                    }
                }
                log.info("clean MappedByteBuffer completed!!!");
            } catch (Exception e) {
                log.error("clean MappedByteBuffer error!!!", e);
            }
        } catch (Exception e) {
            log.error("clean MappedByteBuffer error!!!", e);
        }
    }

    public static void close(final Closeable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (IOException e) {
                log.error("close fail:{}", e.getMessage(), e);
            }
        }
    }

    public static void close(FileInputStream in, MappedByteBuffer byteBuffer) {

        if (null != in) {
            try {
                in.getChannel().close();
                in.close();
            } catch (IOException e) {
                log.error("close error:{}", e.getMessage(), e);
            }
        }
        if (null != byteBuffer) {
            freedMappedByteBuffer(byteBuffer);
        }
    }

    public static String getFileMd5(File file) throws FileNotFoundException {

        String value = null;
        FileInputStream in = new FileInputStream(file);
        MappedByteBuffer byteBuffer = null;
        try {
            byteBuffer = in.getChannel().map(FileChannel.MapMode.READ_ONLY, 0, file.length());
            MessageDigest md5 = MessageDigest.getInstance("MD5");
            md5.update(byteBuffer);
            BigInteger bi = new BigInteger(1, md5.digest());
            value = bi.toString(16);
            if (value.length() < 32) {
                value = "0" + value;
            }
        } catch (Exception e) {
            log.error("encode file md5 error!!!", e);
        } finally {
            FileUtil.close(in, byteBuffer);
        }
        return value;
    }

    public static String getFileMd5(MultipartFile file) {

        try {
            byte[] uploadBytes = file.getBytes();
            return Md5Util.encodeBigIntegerByMd5(uploadBytes, 16);
        } catch (IOException e) {
            log.error("get file md5 error!!!", e);
        }
        return null;
    }

    public static String getExtension(String fileName) {

        if (StringUtils.INDEX_NOT_FOUND
                == Strings.CI.indexOf(fileName, SymbolConstant.SYMBOL_DOT)) {
            return StringUtils.EMPTY;
        }
        String ext =
                StringUtils.substring(
                        fileName, Strings.CI.lastIndexOf(fileName, SymbolConstant.SYMBOL_DOT) + 1);
        return StringUtils.trimToEmpty(ext);
    }
}
