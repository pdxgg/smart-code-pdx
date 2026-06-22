package com.example.codefavorites.codegen;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

public final class MyBatisPlusCodeGenerator {
    private MyBatisPlusCodeGenerator() {
    }

    public static String generate(SqlTableDefinition table, CodeGenerationType type) {
        return generate(table, type, CodeGeneratorPackages.DEFAULT_BASE_PACKAGE);
    }

    public static String generate(SqlTableDefinition table, CodeGenerationType type, String basePackage) {
        CodeGeneratorPackages packages = new CodeGeneratorPackages(basePackage);
        return switch (type) {
            case ENTITY -> generateEntity(table, packages);
            case CONTROLLER -> generateController(table, packages);
            case SERVICE -> generateService(table, packages);
            case SERVICE_IMPL -> generateServiceImpl(table, packages);
            case MAPPER -> generateMapper(table, packages);
            case MAPPER_XML -> generateMapperXml(table, packages);
        };
    }

    public static String generatedName(SqlTableDefinition table, CodeGenerationType type) {
        return switch (type) {
            case ENTITY -> table.getEntityClassName();
            case CONTROLLER -> table.getControllerClassName();
            case SERVICE -> table.getServiceClassName();
            case SERVICE_IMPL -> table.getServiceImplClassName();
            case MAPPER -> table.getMapperClassName();
            case MAPPER_XML -> table.getMapperClassName() + ".xml";
        };
    }

    public static String generatedFileName(SqlTableDefinition table, CodeGenerationType type) {
        String generatedName = generatedName(table, type);
        return type == CodeGenerationType.MAPPER_XML ? generatedName : generatedName + ".java";
    }

    private static String generateEntity(SqlTableDefinition table, CodeGeneratorPackages packages) {
        Set<String> imports = new LinkedHashSet<>();
        imports.add("com.baomidou.mybatisplus.annotation.TableName");
        imports.add("lombok.AllArgsConstructor");
        imports.add("lombok.Builder");
        imports.add("lombok.Data");
        imports.add("lombok.NoArgsConstructor");
        imports.add("java.io.Serial");
        imports.add("java.io.Serializable");

        boolean hasPrimaryKey = table.getColumns().stream().anyMatch(SqlColumnDefinition::isPrimaryKey);
        if (hasPrimaryKey) {
            imports.add("com.baomidou.mybatisplus.annotation.IdType");
            imports.add("com.baomidou.mybatisplus.annotation.TableId");
        }

        for (SqlColumnDefinition column : table.getColumns()) {
            if ("Date".equals(column.getJavaType())) {
                imports.add("java.util.Date");
            } else if ("BigDecimal".equals(column.getJavaType())) {
                imports.add("java.math.BigDecimal");
            }
        }

        StringBuilder builder = new StringBuilder();
        builder.append("package ").append(packages.entityPackage()).append(";\n\n");
        appendImports(builder, imports);
        builder.append("\n");
        appendClassComment(builder, tableCommentOrDefault(table, table.getClassName() + " 实体类"));
        builder.append("@Data\n");
        builder.append("@Builder\n");
        builder.append("@NoArgsConstructor\n");
        builder.append("@AllArgsConstructor\n");
        builder.append("@TableName(value = \"").append(table.getTableName()).append("\")\n");
        builder.append("public class ").append(table.getEntityClassName()).append(" implements Serializable {\n\n");
        builder.append("    @Serial\n");
        builder.append("    private static final long serialVersionUID = 1L;\n");

        for (SqlColumnDefinition column : table.getColumns()) {
            builder.append("\n");
            appendFieldComment(builder, column.getComment());
            if (column.isPrimaryKey()) {
                builder.append("    @TableId(type = IdType.AUTO)\n");
            }
            builder.append("    private ").append(column.getJavaType()).append(" ").append(column.getPropertyName()).append(";\n");
        }

        builder.append("\n");
        builder.append("}\n");
        return builder.toString();
    }

    private static String generateController(SqlTableDefinition table, CodeGeneratorPackages packages) {
        SqlColumnDefinition primaryKey = table.getPrimaryKeyOrDefault();
        String variableName = table.getVariableName();
        String entityName = table.getEntityClassName();
        String serviceName = table.getServiceClassName();
        String serviceFieldName = variableName + "Service";
        String functionName = tableCommentOrDefault(table, table.getClassName());

        StringBuilder builder = new StringBuilder();
        builder.append("package ").append(packages.controllerPackage()).append(";\n\n");
        builder.append("import com.baomidou.mybatisplus.extension.plugins.pagination.Page;\n");
        builder.append("import ").append(packages.entityPackage()).append(".").append(entityName).append(";\n");
        builder.append("import ").append(packages.servicePackage()).append(".").append(serviceName).append(";\n");
        builder.append("import jakarta.annotation.Resource;\n");
        builder.append("import org.springframework.web.bind.annotation.DeleteMapping;\n");
        builder.append("import org.springframework.web.bind.annotation.GetMapping;\n");
        builder.append("import org.springframework.web.bind.annotation.PathVariable;\n");
        builder.append("import org.springframework.web.bind.annotation.PostMapping;\n");
        builder.append("import org.springframework.web.bind.annotation.PutMapping;\n");
        builder.append("import org.springframework.web.bind.annotation.RequestBody;\n");
        builder.append("import org.springframework.web.bind.annotation.RequestMapping;\n");
        builder.append("import org.springframework.web.bind.annotation.RequestParam;\n");
        builder.append("import org.springframework.web.bind.annotation.RestController;\n\n");
        builder.append("import java.util.List;\n\n");
        appendClassComment(builder, functionName + "控制器");
        builder.append("@RestController\n");
        builder.append("@RequestMapping(\"/").append(table.getRestPath()).append("\")\n");
        builder.append("public class ").append(table.getControllerClassName()).append(" {\n\n");
        builder.append("    @Resource\n");
        builder.append("    private ").append(serviceName).append(" ").append(serviceFieldName).append(";\n\n");
        builder.append("    /**\n");
        builder.append("     * 分页查询").append(functionName).append("列表\n");
        builder.append("     */\n");
        builder.append("    @GetMapping(\"/page\")\n");
        builder.append("    public Page<").append(entityName).append("> page(").append(entityName).append(" query,\n");
        builder.append("                                   @RequestParam(defaultValue = \"1\") long current,\n");
        builder.append("                                   @RequestParam(defaultValue = \"10\") long size) {\n");
        builder.append("        return ").append(serviceFieldName).append(".page").append(table.getClassName()).append("(query, current, size);\n");
        builder.append("    }\n\n");
        builder.append("    /**\n");
        builder.append("     * 查询").append(functionName).append("列表\n");
        builder.append("     */\n");
        builder.append("    @GetMapping(\"/list\")\n");
        builder.append("    public List<").append(entityName).append("> list(").append(entityName).append(" query) {\n");
        builder.append("        return ").append(serviceFieldName).append(".list").append(table.getClassName()).append("(query);\n");
        builder.append("    }\n\n");
        builder.append("    /**\n");
        builder.append("     * 获取").append(functionName).append("详情\n");
        builder.append("     */\n");
        builder.append("    @GetMapping(\"/{").append(primaryKey.getPropertyName()).append("}\")\n");
        builder.append("    public ").append(entityName).append(" getInfo(@PathVariable ").append(primaryKey.getJavaType()).append(" ")
                .append(primaryKey.getPropertyName()).append(") {\n");
        builder.append("        return ").append(serviceFieldName).append(".get").append(table.getClassName()).append("By")
                .append(primaryKey.getCapitalizedPropertyName()).append("(").append(primaryKey.getPropertyName()).append(");\n");
        builder.append("    }\n\n");
        builder.append("    /**\n");
        builder.append("     * 新增").append(functionName).append("\n");
        builder.append("     */\n");
        builder.append("    @PostMapping\n");
        builder.append("    public Boolean add(@RequestBody ").append(entityName).append(" ").append(variableName).append(") {\n");
        builder.append("        return ").append(serviceFieldName).append(".add").append(table.getClassName()).append("(").append(variableName).append(");\n");
        builder.append("    }\n\n");
        builder.append("    /**\n");
        builder.append("     * 修改").append(functionName).append("\n");
        builder.append("     */\n");
        builder.append("    @PutMapping\n");
        builder.append("    public Boolean edit(@RequestBody ").append(entityName).append(" ").append(variableName).append(") {\n");
        builder.append("        return ").append(serviceFieldName).append(".update").append(table.getClassName()).append("(").append(variableName).append(");\n");
        builder.append("    }\n\n");
        builder.append("    /**\n");
        builder.append("     * 删除").append(functionName).append("\n");
        builder.append("     */\n");
        builder.append("    @DeleteMapping(\"/{").append(primaryKey.getPropertyName()).append("s}\")\n");
        builder.append("    public Boolean remove(@PathVariable List<").append(primaryKey.getJavaType()).append("> ")
                .append(primaryKey.getPropertyName()).append("s) {\n");
        builder.append("        return ").append(serviceFieldName).append(".delete").append(table.getClassName()).append("By")
                .append(primaryKey.getCapitalizedPropertyName()).append("s(").append(primaryKey.getPropertyName()).append("s);\n");
        builder.append("    }\n");
        builder.append("}\n");
        return builder.toString();
    }

    private static String generateService(SqlTableDefinition table, CodeGeneratorPackages packages) {
        SqlColumnDefinition primaryKey = table.getPrimaryKeyOrDefault();
        String entityName = table.getEntityClassName();
        String variableName = table.getVariableName();
        String functionName = tableCommentOrDefault(table, table.getClassName());

        StringBuilder builder = new StringBuilder();
        builder.append("package ").append(packages.servicePackage()).append(";\n\n");
        builder.append("import com.baomidou.mybatisplus.extension.plugins.pagination.Page;\n");
        builder.append("import com.baomidou.mybatisplus.extension.service.IService;\n");
        builder.append("import ").append(packages.entityPackage()).append(".").append(entityName).append(";\n\n");
        builder.append("import java.util.List;\n\n");
        appendClassComment(builder, functionName + "服务接口");
        builder.append("public interface ").append(table.getServiceClassName())
                .append(" extends IService<").append(entityName).append("> {\n\n");
        builder.append("    ").append(entityName).append(" get").append(table.getClassName()).append("By")
                .append(primaryKey.getCapitalizedPropertyName()).append("(").append(primaryKey.getJavaType()).append(" ")
                .append(primaryKey.getPropertyName()).append(");\n\n");
        builder.append("    List<").append(entityName).append("> list").append(table.getClassName()).append("(")
                .append(entityName).append(" query);\n\n");
        builder.append("    Page<").append(entityName).append("> page").append(table.getClassName()).append("(")
                .append(entityName).append(" query, long current, long size);\n\n");
        builder.append("    Boolean add").append(table.getClassName()).append("(").append(entityName).append(" ")
                .append(variableName).append(");\n\n");
        builder.append("    Boolean update").append(table.getClassName()).append("(").append(entityName).append(" ")
                .append(variableName).append(");\n\n");
        builder.append("    Boolean delete").append(table.getClassName()).append("By")
                .append(primaryKey.getCapitalizedPropertyName()).append("(").append(primaryKey.getJavaType()).append(" ")
                .append(primaryKey.getPropertyName()).append(");\n\n");
        builder.append("    Boolean delete").append(table.getClassName()).append("By")
                .append(primaryKey.getCapitalizedPropertyName()).append("s(List<").append(primaryKey.getJavaType()).append("> ")
                .append(primaryKey.getPropertyName()).append("s);\n");
        builder.append("}\n");
        return builder.toString();
    }

    private static String generateServiceImpl(SqlTableDefinition table, CodeGeneratorPackages packages) {
        SqlColumnDefinition primaryKey = table.getPrimaryKeyOrDefault();
        String entityName = table.getEntityClassName();
        String variableName = table.getVariableName();
        String functionName = tableCommentOrDefault(table, table.getClassName());

        StringBuilder builder = new StringBuilder();
        builder.append("package ").append(packages.serviceImplPackage()).append(";\n\n");
        builder.append("import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;\n");
        builder.append("import com.baomidou.mybatisplus.extension.plugins.pagination.Page;\n");
        builder.append("import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;\n");
        builder.append("import ").append(packages.entityPackage()).append(".").append(entityName).append(";\n");
        builder.append("import ").append(packages.mapperPackage()).append(".").append(table.getMapperClassName()).append(";\n");
        builder.append("import ").append(packages.servicePackage()).append(".").append(table.getServiceClassName()).append(";\n");
        builder.append("import lombok.extern.slf4j.Slf4j;\n");
        builder.append("import org.springframework.stereotype.Service;\n\n");
        builder.append("import java.util.List;\n\n");
        appendClassComment(builder, functionName + "服务实现类");
        builder.append("@Slf4j\n");
        builder.append("@Service\n");
        builder.append("public class ").append(table.getServiceImplClassName())
                .append(" extends ServiceImpl<").append(table.getMapperClassName()).append(", ")
                .append(entityName).append("> implements ").append(table.getServiceClassName()).append(" {\n\n");
        builder.append("    @Override\n");
        builder.append("    public ").append(entityName).append(" get").append(table.getClassName()).append("By")
                .append(primaryKey.getCapitalizedPropertyName()).append("(").append(primaryKey.getJavaType()).append(" ")
                .append(primaryKey.getPropertyName()).append(") {\n");
        builder.append("        return this.getById(").append(primaryKey.getPropertyName()).append(");\n");
        builder.append("    }\n\n");
        builder.append("    @Override\n");
        builder.append("    public List<").append(entityName).append("> list").append(table.getClassName()).append("(")
                .append(entityName).append(" query) {\n");
        builder.append("        return this.list(buildQueryWrapper(query));\n");
        builder.append("    }\n\n");
        builder.append("    @Override\n");
        builder.append("    public Page<").append(entityName).append("> page").append(table.getClassName()).append("(")
                .append(entityName).append(" query, long current, long size) {\n");
        builder.append("        return this.page(new Page<>(current, size), buildQueryWrapper(query));\n");
        builder.append("    }\n\n");
        builder.append("    @Override\n");
        builder.append("    public Boolean add").append(table.getClassName()).append("(").append(entityName).append(" ")
                .append(variableName).append(") {\n");
        builder.append("        return this.save(").append(variableName).append(");\n");
        builder.append("    }\n\n");
        builder.append("    @Override\n");
        builder.append("    public Boolean update").append(table.getClassName()).append("(").append(entityName).append(" ")
                .append(variableName).append(") {\n");
        builder.append("        return this.updateById(").append(variableName).append(");\n");
        builder.append("    }\n\n");
        builder.append("    @Override\n");
        builder.append("    public Boolean delete").append(table.getClassName()).append("By")
                .append(primaryKey.getCapitalizedPropertyName()).append("(").append(primaryKey.getJavaType()).append(" ")
                .append(primaryKey.getPropertyName()).append(") {\n");
        builder.append("        return this.removeById(").append(primaryKey.getPropertyName()).append(");\n");
        builder.append("    }\n\n");
        builder.append("    @Override\n");
        builder.append("    public Boolean delete").append(table.getClassName()).append("By")
                .append(primaryKey.getCapitalizedPropertyName()).append("s(List<").append(primaryKey.getJavaType()).append("> ")
                .append(primaryKey.getPropertyName()).append("s) {\n");
        builder.append("        return this.removeByIds(").append(primaryKey.getPropertyName()).append("s);\n");
        builder.append("    }\n\n");
        builder.append("    private QueryWrapper<").append(entityName).append("> buildQueryWrapper(").append(entityName).append(" query) {\n");
        builder.append("        QueryWrapper<").append(entityName).append("> queryWrapper = new QueryWrapper<>();\n");
        builder.append("        if (query == null) {\n");
        builder.append("            return queryWrapper;\n");
        builder.append("        }\n");
        builder.append("        // TODO 根据业务字段补充查询条件\n");
        builder.append("        return queryWrapper;\n");
        builder.append("    }\n");
        builder.append("}\n");
        return builder.toString();
    }

    private static String generateMapper(SqlTableDefinition table, CodeGeneratorPackages packages) {
        StringBuilder builder = new StringBuilder();
        builder.append("package ").append(packages.mapperPackage()).append(";\n\n");
        builder.append("import com.baomidou.mybatisplus.core.mapper.BaseMapper;\n");
        builder.append("import ").append(packages.entityPackage()).append(".").append(table.getEntityClassName()).append(";\n");
        builder.append("import org.apache.ibatis.annotations.Mapper;\n\n");
        appendClassComment(builder, tableCommentOrDefault(table, table.getClassName() + " Mapper"));
        builder.append("@Mapper\n");
        builder.append("public interface ").append(table.getMapperClassName())
                .append(" extends BaseMapper<").append(table.getEntityClassName()).append("> {\n");
        builder.append("}\n");
        return builder.toString();
    }

    private static String generateMapperXml(SqlTableDefinition table, CodeGeneratorPackages packages) {
        StringBuilder builder = new StringBuilder();
        String resultMapId = table.getClassName() + "Result";
        builder.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        builder.append("<!DOCTYPE mapper PUBLIC \"-//mybatis.org//DTD Mapper 3.0//EN\"\n");
        builder.append("        \"http://mybatis.org/dtd/mybatis-3-mapper.dtd\">\n\n");
        builder.append("<mapper namespace=\"").append(packages.mapperPackage()).append(".").append(table.getMapperClassName()).append("\">\n\n");
        builder.append("    <resultMap id=\"").append(resultMapId).append("\" type=\"").append(packages.entityPackage()).append(".")
                .append(table.getEntityClassName()).append("\">\n");
        for (SqlColumnDefinition column : table.getColumns()) {
            builder.append("        <result property=\"").append(column.getPropertyName()).append("\" column=\"")
                    .append(column.getColumnName()).append("\"/>\n");
        }
        builder.append("    </resultMap>\n\n");
        builder.append("    <sql id=\"Base_Column_List\">\n");
        builder.append("        ");
        for (int i = 0; i < table.getColumns().size(); i++) {
            if (i > 0) {
                builder.append(", ");
            }
            builder.append(table.getColumns().get(i).getColumnName());
        }
        builder.append("\n");
        builder.append("    </sql>\n\n");
        builder.append("</mapper>\n");
        return builder.toString();
    }

    private static void appendImports(StringBuilder builder, Set<String> imports) {
        String text = imports.stream()
                .sorted(Comparator.naturalOrder())
                .map(importName -> "import " + importName + ";")
                .collect(Collectors.joining("\n"));
        builder.append(text).append("\n");
    }

    private static void appendClassComment(StringBuilder builder, String comment) {
        builder.append("/**\n");
        builder.append(" * ").append(comment).append("\n");
        builder.append(" */\n");
    }

    private static void appendFieldComment(StringBuilder builder, String comment) {
        if (comment == null || comment.isBlank()) {
            return;
        }
        builder.append("    /**\n");
        builder.append("     * ").append(comment).append("\n");
        builder.append("     */\n");
    }

    private static String tableCommentOrDefault(SqlTableDefinition table, String defaultComment) {
        return table.getTableComment() == null || table.getTableComment().isBlank()
                ? defaultComment
                : table.getTableComment();
    }
}
