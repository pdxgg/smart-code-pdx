package com.example.codefavorites.codegen;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class SqlTableDefinition {
    private final String tableName;
    private final String tableComment;
    private final String className;
    private final List<SqlColumnDefinition> columns;

    public SqlTableDefinition(String tableName, String tableComment, String className, List<SqlColumnDefinition> columns) {
        this.tableName = tableName;
        this.tableComment = tableComment;
        this.className = className;
        this.columns = List.copyOf(columns);
    }

    public String getTableName() {
        return tableName;
    }

    public String getTableComment() {
        return tableComment;
    }

    public String getClassName() {
        return className;
    }

    public String getVariableName() {
        if (className == null || className.isEmpty()) {
            return className;
        }
        return Character.toLowerCase(className.charAt(0)) + className.substring(1);
    }

    public String getRestPath() {
        return tableName.replace('_', '-').toLowerCase(Locale.ROOT);
    }

    public String getEntityClassName() {
        return className + "Entity";
    }

    public String getServiceClassName() {
        return className + "Service";
    }

    public String getServiceImplClassName() {
        return className + "ServiceImpl";
    }

    public String getMapperClassName() {
        return className + "Mapper";
    }

    public String getControllerClassName() {
        return className + "Controller";
    }

    public Optional<SqlColumnDefinition> getPrimaryKeyColumn() {
        return columns.stream().filter(SqlColumnDefinition::isPrimaryKey).findFirst();
    }

    public SqlColumnDefinition getPrimaryKeyOrDefault() {
        return getPrimaryKeyColumn().orElseGet(() -> new SqlColumnDefinition(
                "id",
                "id",
                "bigint",
                "Long",
                "主键",
                true,
                false
        ));
    }

    public List<SqlColumnDefinition> getColumns() {
        return columns;
    }
}
