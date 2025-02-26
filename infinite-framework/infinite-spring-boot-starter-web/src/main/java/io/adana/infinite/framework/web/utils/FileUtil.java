package io.adana.infinite.framework.web.utils;

import io.adana.infinite.framework.common.domain.consts.SymbolConstant;
import io.adana.infinite.framework.common.utils.encrypted.Md5Util;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import sun.misc.Unsafe;

import java.io.*;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.security.MessageDigest;

/**
 * @author ywb
 * @description:
 * @datetime 2025-02-26 14:10
 * @version: 1.0
 */
@Component
public class FileUtil {

    private final static Logger log = LoggerFactory.getLogger(FileUtil.class);

    private FileUtil () {}

    public static String trimDiagonal(String path) {

        int start;
        int end;
        boolean existHeadDiagonal = path.startsWith(SymbolConstant.SYMBOL_FORWARDSLASH);
        boolean existTailDiagonal = path.endsWith(SymbolConstant.SYMBOL_FORWARDSLASH);
        if (existHeadDiagonal && existTailDiagonal) {
            start = StringUtils.indexOf(path, SymbolConstant.SYMBOL_FORWARDSLASH, 0) + 1;
            end = StringUtils.lastIndexOf(path, SymbolConstant.SYMBOL_FORWARDSLASH);
            return StringUtils.substring(path, start, end);
        } else if (existHeadDiagonal) {
            start = StringUtils.indexOf(path, SymbolConstant.SYMBOL_FORWARDSLASH, 0) + 1;
            return StringUtils.substring(path, start);
        } else if (existTailDiagonal) {
            end = StringUtils.lastIndexOf(path, SymbolConstant.SYMBOL_FORWARDSLASH);
            return StringUtils.substring(path, 0, end);
        }
        return path;
    }

    /**
     * 在MappedByteBuffer释放后再对它进行读操作的话就会引发jvm crash，
     * 在并发情况下很容易发生 正在释放时另一个线程正开始读取，于是crash就发生了。
     * 所以为了系统稳定性释放前一般需要检 查是否还有线程在读或写
     */
    public static void freedMappedByteBuffer(final MappedByteBuffer mappedByteBuffer) {

        try {
            if (mappedByteBuffer == null) {
                return;
            }

            mappedByteBuffer.force();
            try {
                Field theUnsafe = Unsafe.class.getDeclaredField("theUnsafe");
                theUnsafe.setAccessible(true);
                Unsafe unsafe = (Unsafe) theUnsafe.get(null);
                Method invokeCleaner = Unsafe.class.getMethod("invokeCleaner", ByteBuffer.class);
                invokeCleaner.invoke(unsafe, mappedByteBuffer);
                log.info("clean MappedByteBuffer completed!!!");
            } catch (Exception e) {
                log.error("clean MappedByteBuffer error!!!", e);
            }
        } catch (Exception e) {
            log.error("clean MappedByteBuffer error!!!", e);
        }
    }

    public static void close(final Closeable closeable){
        if(closeable != null){
            try {
                closeable.close();
            } catch (IOException e) {
                log.error("close fail:{}", e.getMessage(), e);
            }
        }
    }

    public static void close (FileInputStream in, MappedByteBuffer byteBuffer) {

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

        if (StringUtils.INDEX_NOT_FOUND == StringUtils.indexOf(fileName, SymbolConstant.SYMBOL_DOT)) {
            return StringUtils.EMPTY;
        }
        String ext = StringUtils.substring(fileName,
                StringUtils.lastIndexOf(fileName, SymbolConstant.SYMBOL_DOT) + 1);
        return StringUtils.trimToEmpty(ext);
    }
}
