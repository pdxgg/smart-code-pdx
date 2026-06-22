package com.example.codefavorites.config;

public record ConfigTransferSummary(int snippetCount, int translationProfileCount, String generatorBasePackage) {
    public String displayText() {
        return "代码片段 " + snippetCount
                + " 个，翻译环境 " + translationProfileCount
                + " 个，包路径 " + generatorBasePackage;
    }
}
