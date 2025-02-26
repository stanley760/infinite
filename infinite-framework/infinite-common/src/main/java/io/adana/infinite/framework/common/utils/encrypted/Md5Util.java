package io.adana.infinite.framework.common.utils.encrypted;

import lombok.extern.slf4j.Slf4j;
import org.apache.logging.log4j.util.Strings;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

import static java.security.MessageDigest.getInstance;

/**
 * @author simon
 * @email merin@outlook.com
 * @date 2019/2/27
 * @description Encode by md5
 */
@Slf4j
public class Md5Util {

    public static String encodeBase64ByMd5(String str) {

        byte[] secretBytes = str.getBytes(StandardCharsets.UTF_8);

        return encodeBase64StringByMd5(secretBytes);

    }

    public static String encodeBase64StringByMd5(byte[] bytes) {
        try {
            //Algorithm MD5
            MessageDigest md5 = getInstance("MD5");
            byte[] digest = md5.digest(bytes);
            //Encode by base64
            return Base64.getEncoder().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            log.error("*********It occurred a exception which is ", e.getCause());
            return Strings.EMPTY;
        }
    }

    public static String encodeBigIntegerByMd5(byte[] bytes, int radix) {
        try {
            //Algorithm MD5
            MessageDigest md5 = getInstance("MD5");
            byte[] digest = md5.digest(bytes);
            //Encode by base64
            return new BigInteger(1, digest).toString(radix);
        } catch (NoSuchAlgorithmException e) {
            log.error("*********It occurred a exception which is ", e.getCause());
            return Strings.EMPTY;
        }
    }
}
