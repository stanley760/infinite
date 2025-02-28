package io.adana.infinite.framework.common.utils.file;

import io.adana.infinite.framework.common.domain.consts.SymbolConstant;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * @author ywb
 * @description: Gzip's tool kit.
 * @datetime 2022-12-01 10:17
 * @version: 1.0
 */
public class GzipUtil {
    private static final Logger log = LoggerFactory.getLogger(GzipUtil.class);

    /**
     * compress with the code of gzip.
     *
     * @param source the pattern of String
     * @return {@link Byte[]}
     */
    public static byte[] compress(String source) {
        return compress(source, StandardCharsets.UTF_8.name());
    }

    /**
     * compress with using defined transformation Format
     *
     * @param source the pattern of String.
     * @param encode the code which transfer.
     * @return {@link Byte[]}
     */
    public static byte[] compress(String source, String encode) {
        if (source == null || StringUtils.equals(source, "")) {
            return new byte[0];
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (GZIPOutputStream gout = new GZIPOutputStream(out)) {
            gout.write(source.getBytes(encode));
        } catch (IOException ex) {
            log.error("It occurred an exception:", ex);
        }
        return out.toByteArray();
    }

    /**
     * decompress with the utf-8 encoding.
     *
     * @param source the type of array.
     * @return {@link String}
     * @throws IOException errors
     */
    public static String deCompress2String(byte[] source) throws IOException {
        return deCompress2String(source, StandardCharsets.UTF_8.name());
    }

    /**
     * transfer to the type of String
     *
     * @param source the type of array.
     * @param encode the code which transfer.
     * @return {@link String}
     * @throws IOException errors
     */
    public static String deCompress2String(byte[] source, String encode) throws IOException {
        byte[] bytes = deCompress(source, encode);
        return new String(bytes);
    }

    /**
     * decompress with gzip using utf-8
     *
     * @param source the type of array.
     * @return {@link Byte[]}
     * @throws IOException errors
     */
    public static byte[] deCompress(byte[] source) throws IOException {
        return deCompress(source, StandardCharsets.UTF_8.name());
    }

    /**
     * decompress with gzip and return the type of array.
     *
     * @param source the type of array.
     * @param encode the code which transfer.
     * @return {@link Byte[]}
     * @throws IOException errors
     */
    public static byte[] deCompress(byte[] source, String encode) throws IOException {
        if (source == null || source.length == 0) {
            return new byte[0];
        }
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ByteArrayInputStream in = new ByteArrayInputStream(source);
            GZIPInputStream gin = new GZIPInputStream(in);
            byte[] buffer = new byte[256];
            int index;
            while ((index = gin.read(buffer)) >= 0) {
                out.write(buffer, 0, index);
            }
            return out.toByteArray();
        } catch (IOException ex) {
            log.error("It occurred an exception:", ex);
            throw new IOException("fail to decompress with gzip.");
        }
    }

    /**
     *
     * @param fileName
     * @param dataArr
     * @throws IOException errors
     */
    public static void writeFile(String fileName, byte[] dataArr) throws IOException {
        String filePath = SymbolConstant.SYMBOL_FORWARDSLASH + fileName;
        File file = new File(filePath);
        if (file.exists()) {
            file.delete();
        }
        FileOutputStream fos = new FileOutputStream(file);
        fos.write(dataArr, 0, dataArr.length);
        fos.flush();
        fos.close();
    }
}
