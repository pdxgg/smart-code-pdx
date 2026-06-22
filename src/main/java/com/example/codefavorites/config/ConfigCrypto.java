package com.example.codefavorites.config;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.Base64;
import java.util.Properties;

final class ConfigCrypto {
    private static final String HEADER = "smart-code-pdx-config";
    private static final String FILE_VERSION = "1";
    private static final int SALT_BYTES = 16;
    private static final int IV_BYTES = 12;
    private static final int KEY_BITS = 256;
    private static final int GCM_TAG_BITS = 128;
    private static final int PBKDF2_ITERATIONS = 120_000;

    private ConfigCrypto() {
    }

    static String encrypt(String plainText, char[] password) throws ConfigTransferException {
        validatePassword(password);
        try {
            SecureRandom secureRandom = new SecureRandom();
            byte[] salt = new byte[SALT_BYTES];
            byte[] iv = new byte[IV_BYTES];
            secureRandom.nextBytes(salt);
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, createKey(password, salt), new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

            Properties properties = new Properties();
            properties.setProperty("format", HEADER);
            properties.setProperty("version", FILE_VERSION);
            properties.setProperty("kdf", "PBKDF2WithHmacSHA256");
            properties.setProperty("iterations", String.valueOf(PBKDF2_ITERATIONS));
            properties.setProperty("cipher", "AES/GCM/NoPadding");
            properties.setProperty("salt", Base64.getEncoder().encodeToString(salt));
            properties.setProperty("iv", Base64.getEncoder().encodeToString(iv));
            properties.setProperty("payload", Base64.getEncoder().encodeToString(encrypted));
            return toPropertiesText(properties);
        } catch (Exception exception) {
            throw new ConfigTransferException("配置加密失败：" + exception.getMessage(), exception);
        }
    }

    static String decrypt(String encryptedText, char[] password) throws ConfigTransferException {
        validatePassword(password);
        try {
            Properties properties = new Properties();
            properties.load(new java.io.StringReader(encryptedText));
            if (!HEADER.equals(properties.getProperty("format"))) {
                throw new ConfigTransferException("配置文件格式不正确。");
            }
            if (!FILE_VERSION.equals(properties.getProperty("version"))) {
                throw new ConfigTransferException("暂不支持该配置文件版本：" + properties.getProperty("version"));
            }

            byte[] salt = Base64.getDecoder().decode(required(properties, "salt"));
            byte[] iv = Base64.getDecoder().decode(required(properties, "iv"));
            byte[] payload = Base64.getDecoder().decode(required(properties, "payload"));

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, createKey(password, salt), new GCMParameterSpec(GCM_TAG_BITS, iv));
            return new String(cipher.doFinal(payload), StandardCharsets.UTF_8);
        } catch (ConfigTransferException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ConfigTransferException("配置解密失败，请检查文件和密码是否正确。", exception);
        }
    }

    private static SecretKeySpec createKey(char[] password, byte[] salt) throws Exception {
        SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        KeySpec keySpec = new PBEKeySpec(password, salt, PBKDF2_ITERATIONS, KEY_BITS);
        return new SecretKeySpec(factory.generateSecret(keySpec).getEncoded(), "AES");
    }

    private static String required(Properties properties, String key) throws ConfigTransferException {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new ConfigTransferException("配置文件缺少字段：" + key);
        }
        return value.trim();
    }

    private static void validatePassword(char[] password) throws ConfigTransferException {
        if (password == null || password.length < 6) {
            throw new ConfigTransferException("密码至少需要 6 位。");
        }
    }

    private static String toPropertiesText(Properties properties) {
        StringBuilder builder = new StringBuilder();
        builder.append("# Smart Code PDX encrypted config\n");
        for (String key : new String[]{"format", "version", "kdf", "iterations", "cipher", "salt", "iv", "payload"}) {
            builder.append(key).append('=').append(properties.getProperty(key)).append('\n');
        }
        return builder.toString();
    }
}
