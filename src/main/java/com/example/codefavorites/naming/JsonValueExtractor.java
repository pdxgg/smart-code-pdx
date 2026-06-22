package com.example.codefavorites.naming;

final class JsonValueExtractor {
    private JsonValueExtractor() {
    }

    static String extractString(String json, String key) throws TranslationException {
        String marker = "\"" + key + "\"";
        int keyIndex = json.indexOf(marker);
        if (keyIndex < 0) {
            throw new TranslationException("响应缺少字段：" + key);
        }

        int colonIndex = json.indexOf(':', keyIndex + marker.length());
        if (colonIndex < 0) {
            throw new TranslationException("响应字段格式异常：" + key);
        }

        int quoteIndex = json.indexOf('"', colonIndex + 1);
        if (quoteIndex < 0) {
            throw new TranslationException("响应字段不是字符串：" + key);
        }

        return readJsonString(json, quoteIndex);
    }

    static String extractFirstArrayString(String json, String key) throws TranslationException {
        String marker = "\"" + key + "\"";
        int keyIndex = json.indexOf(marker);
        if (keyIndex < 0) {
            throw new TranslationException("响应缺少字段：" + key);
        }

        int arrayIndex = json.indexOf('[', keyIndex + marker.length());
        if (arrayIndex < 0) {
            throw new TranslationException("响应字段不是数组：" + key);
        }

        int quoteIndex = json.indexOf('"', arrayIndex + 1);
        if (quoteIndex < 0) {
            throw new TranslationException("响应数组为空：" + key);
        }

        return readJsonString(json, quoteIndex);
    }

    private static String readJsonString(String json, int openingQuoteIndex) throws TranslationException {
        StringBuilder builder = new StringBuilder();
        for (int i = openingQuoteIndex + 1; i < json.length(); i++) {
            char ch = json.charAt(i);
            if (ch == '"') {
                return builder.toString();
            }
            if (ch != '\\') {
                builder.append(ch);
                continue;
            }

            if (++i >= json.length()) {
                throw new TranslationException("JSON 转义字符不完整");
            }
            char escaped = json.charAt(i);
            switch (escaped) {
                case '"' -> builder.append('"');
                case '\\' -> builder.append('\\');
                case '/' -> builder.append('/');
                case 'b' -> builder.append('\b');
                case 'f' -> builder.append('\f');
                case 'n' -> builder.append('\n');
                case 'r' -> builder.append('\r');
                case 't' -> builder.append('\t');
                case 'u' -> {
                    if (i + 4 >= json.length()) {
                        throw new TranslationException("JSON unicode 转义字符不完整");
                    }
                    String hex = json.substring(i + 1, i + 5);
                    try {
                        builder.append((char) Integer.parseInt(hex, 16));
                    } catch (NumberFormatException exception) {
                        throw new TranslationException("JSON unicode 转义字符异常", exception);
                    }
                    i += 4;
                }
                default -> builder.append(escaped);
            }
        }
        throw new TranslationException("JSON 字符串未闭合");
    }
}
