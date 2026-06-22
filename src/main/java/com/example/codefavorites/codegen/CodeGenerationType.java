package com.example.codefavorites.codegen;

public enum CodeGenerationType {
    ENTITY("Entity", "Entity"),
    CONTROLLER("Controller", "Controller"),
    SERVICE("Service 接口", "Service"),
    SERVICE_IMPL("ServiceImpl 实现类", "ServiceImpl"),
    MAPPER("Mapper 接口", "Mapper"),
    MAPPER_XML("Mapper.xml", "Mapper.xml");

    private final String menuText;
    private final String fileSuffix;

    CodeGenerationType(String menuText, String fileSuffix) {
        this.menuText = menuText;
        this.fileSuffix = fileSuffix;
    }

    public String getMenuText() {
        return menuText;
    }

    public String getFileSuffix() {
        return fileSuffix;
    }
}
