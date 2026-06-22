package com.example.codefavorites.naming;

public enum TranslationDirection {
    CHINESE_TO_ENGLISH("中文 -> 英文", "zh", "en", "zh-CHS", "en"),
    ENGLISH_TO_CHINESE("英文 -> 中文", "en", "zh", "en", "zh-CHS");

    private final String displayName;
    private final String tencentSource;
    private final String tencentTarget;
    private final String youdaoSource;
    private final String youdaoTarget;

    TranslationDirection(
            String displayName,
            String tencentSource,
            String tencentTarget,
            String youdaoSource,
            String youdaoTarget
    ) {
        this.displayName = displayName;
        this.tencentSource = tencentSource;
        this.tencentTarget = tencentTarget;
        this.youdaoSource = youdaoSource;
        this.youdaoTarget = youdaoTarget;
    }

    public String displayName() {
        return displayName;
    }

    String tencentSource() {
        return tencentSource;
    }

    String tencentTarget() {
        return tencentTarget;
    }

    String youdaoSource() {
        return youdaoSource;
    }

    String youdaoTarget() {
        return youdaoTarget;
    }
}
