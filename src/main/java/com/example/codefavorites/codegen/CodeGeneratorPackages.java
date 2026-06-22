package com.example.codefavorites.codegen;

public final class CodeGeneratorPackages {
    public static final String DEFAULT_BASE_PACKAGE = "com.example.demo";

    private final String basePackage;

    public CodeGeneratorPackages(String basePackage) {
        String normalized = basePackage == null ? "" : basePackage.trim();
        this.basePackage = normalized.isBlank() ? DEFAULT_BASE_PACKAGE : normalized;
    }

    public String entityPackage() {
        return basePackage + ".entity";
    }

    public String controllerPackage() {
        return basePackage + ".controller";
    }

    public String servicePackage() {
        return basePackage + ".service";
    }

    public String serviceImplPackage() {
        return basePackage + ".service.impl";
    }

    public String mapperPackage() {
        return basePackage + ".mapper";
    }
}
