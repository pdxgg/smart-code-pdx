package com.example.codefavorites.codegen;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CreateTableSqlParser {
    private static final Pattern CREATE_TABLE_PATTERN = Pattern.compile(
            "(?is)\\bCREATE\\s+TABLE\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?((?:`[^`]+`|[\\w]+)(?:\\s*\\.\\s*(?:`[^`]+`|[\\w]+))?)\\s*\\("
    );
    private static final Pattern COMMENT_PATTERN = Pattern.compile("(?is)\\bCOMMENT\\s*(?:=\\s*)?'((?:''|\\\\'|[^'])*)'");
    private static final Pattern PRIMARY_KEY_PATTERN = Pattern.compile("(?is)\\bPRIMARY\\s+KEY\\s*\\(([^)]*)\\)");

    private CreateTableSqlParser() {
    }

    public static SqlTableDefinition parse(String sql) throws SqlParseException {
        if (sql == null || sql.isBlank()) {
            throw new SqlParseException("请先框选一条 CREATE TABLE 建表语句。");
        }

        String normalized = stripLineComments(sql).trim();
        Matcher createMatcher = CREATE_TABLE_PATTERN.matcher(normalized);
        if (!createMatcher.find()) {
            throw new SqlParseException("请选择一条完整的 CREATE TABLE 建表语句后再生成代码。");
        }
        if (createMatcher.find()) {
            throw new SqlParseException("暂不支持一次生成多张表，请只选择一条 CREATE TABLE 语句。");
        }

        createMatcher.reset();
        createMatcher.find();

        String tableName = normalizeIdentifier(lastNamePart(createMatcher.group(1)));
        int openParen = normalized.indexOf('(', createMatcher.end() - 1);
        int closeParen = findMatchingParen(normalized, openParen);
        if (openParen < 0 || closeParen < 0) {
            throw new SqlParseException("请选择一条完整的 CREATE TABLE 建表语句后再生成代码。");
        }

        String body = normalized.substring(openParen + 1, closeParen);
        String tableOptions = normalized.substring(closeParen + 1);
        String tableComment = extractComment(tableOptions);
        String className = toUpperCamel(tableName);

        Set<String> primaryKeys = parsePrimaryKeys(body);
        List<SqlColumnDefinition> columns = parseColumns(body, primaryKeys);
        if (columns.isEmpty()) {
            throw new SqlParseException("未解析到字段信息，请检查 SQL 是否完整。");
        }

        return new SqlTableDefinition(tableName, tableComment, className, columns);
    }

    private static List<SqlColumnDefinition> parseColumns(String body, Set<String> primaryKeys) {
        List<SqlColumnDefinition> columns = new ArrayList<>();
        for (String segment : splitTopLevel(body)) {
            String definition = segment.trim();
            if (definition.isEmpty() || isTableConstraint(definition)) {
                continue;
            }

            ParsedColumnHead head = parseColumnHead(definition);
            if (head == null) {
                continue;
            }

            String columnName = normalizeIdentifier(head.name);
            String lowerDefinition = definition.toLowerCase(Locale.ROOT);
            boolean inlinePrimaryKey = lowerDefinition.matches("(?s).*\\bprimary\\s+key\\b.*");
            boolean primaryKey = primaryKeys.contains(columnName.toLowerCase(Locale.ROOT)) || inlinePrimaryKey;
            boolean autoIncrement = lowerDefinition.contains("auto_increment");
            String comment = extractComment(definition);

            columns.add(new SqlColumnDefinition(
                    columnName,
                    toLowerCamel(columnName),
                    head.type,
                    toJavaType(head.type),
                    comment,
                    primaryKey,
                    autoIncrement
            ));
        }
        return columns;
    }

    private static ParsedColumnHead parseColumnHead(String definition) {
        int index = skipWhitespace(definition, 0);
        if (index >= definition.length()) {
            return null;
        }

        Token nameToken = readIdentifier(definition, index);
        if (nameToken == null) {
            return null;
        }
        index = skipWhitespace(definition, nameToken.end);

        Token typeToken = readSqlType(definition, index);
        if (typeToken == null) {
            return null;
        }

        return new ParsedColumnHead(nameToken.value, typeToken.value);
    }

    private static Set<String> parsePrimaryKeys(String body) {
        Set<String> primaryKeys = new HashSet<>();
        for (String segment : splitTopLevel(body)) {
            Matcher matcher = PRIMARY_KEY_PATTERN.matcher(segment);
            if (!matcher.find()) {
                continue;
            }
            for (String part : matcher.group(1).split(",")) {
                String key = normalizeIdentifier(part.trim());
                if (!key.isBlank()) {
                    primaryKeys.add(key.toLowerCase(Locale.ROOT));
                }
            }
        }
        return primaryKeys;
    }

    private static boolean isTableConstraint(String definition) {
        String lower = definition.toLowerCase(Locale.ROOT);
        return lower.startsWith("primary key")
                || lower.startsWith("key ")
                || lower.startsWith("index ")
                || lower.startsWith("unique ")
                || lower.startsWith("constraint ")
                || lower.startsWith("foreign key")
                || lower.startsWith("fulltext ")
                || lower.startsWith("spatial ");
    }

    private static List<String> splitTopLevel(String text) {
        List<String> parts = new ArrayList<>();
        int start = 0;
        int depth = 0;
        boolean inSingleQuote = false;
        boolean inBacktick = false;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            char next = i + 1 < text.length() ? text.charAt(i + 1) : '\0';

            if (inSingleQuote) {
                if (ch == '\\' && next != '\0') {
                    i++;
                } else if (ch == '\'' && next == '\'') {
                    i++;
                } else if (ch == '\'') {
                    inSingleQuote = false;
                }
                continue;
            }
            if (inBacktick) {
                if (ch == '`') {
                    inBacktick = false;
                }
                continue;
            }

            if (ch == '\'') {
                inSingleQuote = true;
            } else if (ch == '`') {
                inBacktick = true;
            } else if (ch == '(') {
                depth++;
            } else if (ch == ')') {
                depth = Math.max(0, depth - 1);
            } else if (ch == ',' && depth == 0) {
                parts.add(text.substring(start, i));
                start = i + 1;
            }
        }
        parts.add(text.substring(start));
        return parts;
    }

    private static int findMatchingParen(String text, int openParen) {
        if (openParen < 0) {
            return -1;
        }
        int depth = 0;
        boolean inSingleQuote = false;
        boolean inBacktick = false;
        for (int i = openParen; i < text.length(); i++) {
            char ch = text.charAt(i);
            char next = i + 1 < text.length() ? text.charAt(i + 1) : '\0';

            if (inSingleQuote) {
                if (ch == '\\' && next != '\0') {
                    i++;
                } else if (ch == '\'' && next == '\'') {
                    i++;
                } else if (ch == '\'') {
                    inSingleQuote = false;
                }
                continue;
            }
            if (inBacktick) {
                if (ch == '`') {
                    inBacktick = false;
                }
                continue;
            }

            if (ch == '\'') {
                inSingleQuote = true;
            } else if (ch == '`') {
                inBacktick = true;
            } else if (ch == '(') {
                depth++;
            } else if (ch == ')') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    private static Token readIdentifier(String text, int start) {
        if (start >= text.length()) {
            return null;
        }
        if (text.charAt(start) == '`') {
            int end = text.indexOf('`', start + 1);
            if (end < 0) {
                return null;
            }
            return new Token(text.substring(start + 1, end), end + 1);
        }
        int index = start;
        while (index < text.length()) {
            char ch = text.charAt(index);
            if (Character.isLetterOrDigit(ch) || ch == '_' || ch == '$') {
                index++;
            } else {
                break;
            }
        }
        if (index == start) {
            return null;
        }
        return new Token(text.substring(start, index), index);
    }

    private static Token readSqlType(String text, int start) {
        int index = start;
        while (index < text.length()) {
            char ch = text.charAt(index);
            if (Character.isLetterOrDigit(ch) || ch == '_' || ch == ' ' || ch == '(' || ch == ')' || ch == ',') {
                index++;
                if (ch == ')' || Character.isWhitespace(ch)) {
                    String value = text.substring(start, index).trim();
                    if (isCompleteType(value)) {
                        return new Token(value, index);
                    }
                }
            } else {
                break;
            }
        }
        if (index == start) {
            return null;
        }
        String value = text.substring(start, index).trim();
        int firstSpace = value.indexOf(' ');
        if (firstSpace > 0 && !isMultiWordType(value)) {
            value = value.substring(0, firstSpace);
        }
        return new Token(value, index);
    }

    private static boolean isCompleteType(String value) {
        int open = value.indexOf('(');
        int close = value.indexOf(')');
        return open < 0 || close > open;
    }

    private static boolean isMultiWordType(String value) {
        String lower = value.toLowerCase(Locale.ROOT);
        return lower.startsWith("double precision")
                || lower.startsWith("character varying")
                || lower.startsWith("unsigned bigint")
                || lower.startsWith("unsigned int");
    }

    private static int skipWhitespace(String text, int start) {
        int index = start;
        while (index < text.length() && Character.isWhitespace(text.charAt(index))) {
            index++;
        }
        return index;
    }

    private static String extractComment(String text) {
        Matcher matcher = COMMENT_PATTERN.matcher(text);
        String comment = "";
        while (matcher.find()) {
            comment = matcher.group(1);
        }
        return comment.replace("''", "'").replace("\\'", "'").trim();
    }

    private static String toJavaType(String sqlType) {
        String baseType = sqlType.toLowerCase(Locale.ROOT).trim();
        int parenIndex = baseType.indexOf('(');
        if (parenIndex >= 0) {
            baseType = baseType.substring(0, parenIndex).trim();
        }
        baseType = baseType.replace(" unsigned", "").trim();

        return switch (baseType) {
            case "bigint" -> "Long";
            case "int", "integer", "tinyint", "smallint", "mediumint" -> "Integer";
            case "varchar", "char", "text", "mediumtext", "longtext", "json" -> "String";
            case "datetime", "timestamp", "date", "time" -> "Date";
            case "decimal", "numeric" -> "BigDecimal";
            case "double", "double precision" -> "Double";
            case "float" -> "Float";
            case "bit" -> "Boolean";
            case "blob", "binary", "varbinary", "longblob", "mediumblob", "tinyblob" -> "byte[]";
            default -> "String";
        };
    }

    private static String stripLineComments(String sql) {
        return sql.replaceAll("(?m)^\\s*--.*$", "");
    }

    private static String lastNamePart(String name) {
        String[] parts = name.split("\\.");
        return parts[parts.length - 1].trim();
    }

    private static String normalizeIdentifier(String identifier) {
        String result = identifier.trim();
        if (result.startsWith("`") && result.endsWith("`") && result.length() > 1) {
            result = result.substring(1, result.length() - 1);
        }
        return result.replace("`", "").trim();
    }

    private static String toUpperCamel(String value) {
        String lowerCamel = toLowerCamel(value);
        if (lowerCamel.isEmpty()) {
            return lowerCamel;
        }
        return Character.toUpperCase(lowerCamel.charAt(0)) + lowerCamel.substring(1);
    }

    private static String toLowerCamel(String value) {
        String normalized = normalizeIdentifier(value).toLowerCase(Locale.ROOT);
        StringBuilder builder = new StringBuilder();
        boolean upperNext = false;
        for (int i = 0; i < normalized.length(); i++) {
            char ch = normalized.charAt(i);
            if (ch == '_' || ch == '-' || ch == ' ') {
                upperNext = builder.length() > 0;
                continue;
            }
            if (upperNext) {
                builder.append(Character.toUpperCase(ch));
                upperNext = false;
            } else {
                builder.append(ch);
            }
        }
        return builder.toString();
    }

    private record Token(String value, int end) {
    }

    private record ParsedColumnHead(String name, String type) {
    }
}
