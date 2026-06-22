package com.example.codefavorites.naming;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

final class TranslationCrypto {
    private TranslationCrypto() {
    }

    static String sha256Hex(String value) throws TranslationException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return toHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new TranslationException("当前 JDK 不支持 SHA-256", exception);
        }
    }

    static byte[] hmacSha256(byte[] key, String value) throws TranslationException {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
        } catch (Exception exception) {
            throw new TranslationException("HMAC-SHA256 签名失败", exception);
        }
    }

    static String hmacSha256Hex(byte[] key, String value) throws TranslationException {
        return toHex(hmacSha256(key, value));
    }

    static String toHex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            builder.append(String.format("%02x", b & 0xff));
        }
        return builder.toString();
    }
}
