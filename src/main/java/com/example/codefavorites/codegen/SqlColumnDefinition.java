package com.example.codefavorites.codegen;

public final class SqlColumnDefinition {
    private final String columnName;
    private final String propertyName;
    private final String sqlType;
    private final String javaType;
    private final String comment;
    private final boolean primaryKey;
    private final boolean autoIncrement;

    public SqlColumnDefinition(
            String columnName,
            String propertyName,
            String sqlType,
            String javaType,
            String comment,
            boolean primaryKey,
            boolean autoIncrement
    ) {
        this.columnName = columnName;
        this.propertyName = propertyName;
        this.sqlType = sqlType;
        this.javaType = javaType;
        this.comment = comment;
        this.primaryKey = primaryKey;
        this.autoIncrement = autoIncrement;
    }

    public String getColumnName() {
        return columnName;
    }

    public String getPropertyName() {
        return propertyName;
    }

    public String getCapitalizedPropertyName() {
        if (propertyName == null || propertyName.isEmpty()) {
            return propertyName;
        }
        return Character.toUpperCase(propertyName.charAt(0)) + propertyName.substring(1);
    }

    public String getSqlType() {
        return sqlType;
    }

    public String getJavaType() {
        return javaType;
    }

    public String getComment() {
        return comment;
    }

    public boolean isPrimaryKey() {
        return primaryKey;
    }

    public boolean isAutoIncrement() {
        return autoIncrement;
    }
}
