package com.example.codefavorites.naming;

import com.example.codefavorites.CodeFavoritesService;

public final class VariableNameTranslationService {
    private VariableNameTranslationService() {
    }

    public static TranslationResult translate(String text, CodeFavoritesService settings) throws TranslationException {
        if (text == null || text.isBlank()) {
            throw new TranslationException("请输入变量中文含义");
        }
        return TranslationService.translate(text, TranslationDirection.CHINESE_TO_ENGLISH, settings);
    }
}
