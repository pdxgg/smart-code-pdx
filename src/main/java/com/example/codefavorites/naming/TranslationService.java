package com.example.codefavorites.naming;

import com.example.codefavorites.CodeFavoritesService;

import java.util.ArrayList;
import java.util.List;

public final class TranslationService {
    private TranslationService() {
    }

    public static TranslationResult translate(String text, TranslationDirection direction, CodeFavoritesService settings) throws TranslationException {
        if (text == null || text.isBlank()) {
            throw new TranslationException("请输入需要翻译的内容");
        }
        if (settings == null || !settings.isRemoteTranslationEnabled()) {
            throw new TranslationException("当前翻译环境未启用远程翻译");
        }

        List<String> errors = new ArrayList<>();
        int timeoutMillis = settings.getTranslationTimeoutMillis();

        if (settings.hasTencentCredentials()) {
            try {
                return new TencentTranslationClient(
                        settings.getTencentSecretId(),
                        settings.getTencentSecretKey(),
                        timeoutMillis
                ).translate(text, direction.tencentSource(), direction.tencentTarget());
            } catch (TranslationException exception) {
                errors.add(exception.getMessage());
            }
        } else {
            errors.add("腾讯翻译未配置密钥");
        }

        if (settings.hasYoudaoCredentials()) {
            try {
                return new YoudaoTranslationClient(
                        settings.getYoudaoAppId(),
                        settings.getYoudaoAppSecret(),
                        timeoutMillis
                ).translate(text, direction.youdaoSource(), direction.youdaoTarget());
            } catch (TranslationException exception) {
                errors.add(exception.getMessage());
            }
        } else {
            errors.add("有道翻译未配置密钥");
        }

        throw new TranslationException(String.join("；", errors));
    }
}
