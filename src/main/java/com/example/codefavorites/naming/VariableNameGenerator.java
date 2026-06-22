package com.example.codefavorites.naming;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class VariableNameGenerator {
    private static final Map<String, String> DICTIONARY = createDictionary();
    private static final Map<String, String> ENGLISH_WORD_OVERRIDES = createEnglishWordOverrides();
    private static final List<String> TERMS = DICTIONARY.keySet().stream()
            .sorted(Comparator.comparingInt(String::length).reversed())
            .toList();

    private VariableNameGenerator() {
    }

    public static String generate(String input) {
        if (input == null || input.isBlank()) {
            return "";
        }

        List<String> words = containsChinese(input)
                ? tokenizeChinese(input)
                : tokenizeEnglish(input);
        if (words.isEmpty()) {
            return "";
        }
        return toLowerCamel(words);
    }

    private static List<String> tokenizeChinese(String input) {
        List<String> words = new ArrayList<>();
        String text = input.trim();
        int index = 0;
        while (index < text.length()) {
            char ch = text.charAt(index);
            if (isSeparator(ch) || ch == '的') {
                index++;
                continue;
            }

            if (isAsciiWordChar(ch)) {
                int end = index + 1;
                while (end < text.length() && isAsciiWordChar(text.charAt(end))) {
                    end++;
                }
                words.addAll(tokenizeEnglish(text.substring(index, end)));
                index = end;
                continue;
            }

            String matchedTerm = null;
            for (String term : TERMS) {
                if (text.startsWith(term, index)) {
                    matchedTerm = term;
                    break;
                }
            }

            if (matchedTerm != null) {
                words.add(DICTIONARY.get(matchedTerm));
                index += matchedTerm.length();
            } else {
                index++;
            }
        }
        return words;
    }

    private static List<String> tokenizeEnglish(String input) {
        List<String> words = new ArrayList<>();
        String spacedInput = input.replaceAll("([a-z0-9])([A-Z])", "$1 $2");
        for (String raw : spacedInput.split("[^A-Za-z0-9]+")) {
            if (raw.isBlank()) {
                continue;
            }
            String normalized = raw.toLowerCase(Locale.ROOT);
            words.add(ENGLISH_WORD_OVERRIDES.getOrDefault(normalized, normalized));
        }
        return words;
    }

    private static String toLowerCamel(List<String> words) {
        StringBuilder builder = new StringBuilder();
        for (String word : words) {
            if (word == null || word.isBlank()) {
                continue;
            }
            String normalized = word.trim();
            if (builder.isEmpty()) {
                builder.append(lowerFirst(normalized));
            } else {
                builder.append(upperFirst(normalized));
            }
        }
        return builder.toString();
    }

    private static String lowerFirst(String value) {
        if (value.isEmpty()) {
            return value;
        }
        return Character.toLowerCase(value.charAt(0)) + value.substring(1);
    }

    private static String upperFirst(String value) {
        if (value.isEmpty()) {
            return value;
        }
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private static boolean containsChinese(String value) {
        for (int i = 0; i < value.length(); i++) {
            Character.UnicodeScript script = Character.UnicodeScript.of(value.charAt(i));
            if (script == Character.UnicodeScript.HAN) {
                return true;
            }
        }
        return false;
    }

    private static boolean isAsciiWordChar(char ch) {
        return (ch >= 'A' && ch <= 'Z') || (ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9') || ch == '_';
    }

    private static boolean isSeparator(char ch) {
        return Character.isWhitespace(ch)
                || ch == '_' || ch == '-' || ch == '/'
                || ch == ',' || ch == '，' || ch == '.' || ch == '。'
                || ch == ':' || ch == '：' || ch == ';' || ch == '；'
                || ch == '(' || ch == ')' || ch == '（' || ch == '）';
    }

    private static Map<String, String> createDictionary() {
        Map<String, String> words = new LinkedHashMap<>();
        words.put("创建时间", "createTime");
        words.put("更新时间", "updateTime");
        words.put("删除时间", "deleteTime");
        words.put("开始时间", "startTime");
        words.put("结束时间", "endTime");
        words.put("过期时间", "expireTime");
        words.put("登录时间", "loginTime");
        words.put("注册时间", "registerTime");
        words.put("用户名称", "userName");
        words.put("用户名", "userName");
        words.put("手机号", "phone");
        words.put("手机号码", "phoneNumber");
        words.put("邮箱", "email");
        words.put("密码", "password");
        words.put("验证码", "captcha");
        words.put("订单号", "orderNo");
        words.put("订单编号", "orderNo");
        words.put("商品名称", "productName");
        words.put("是否删除", "isDelete");
        words.put("是否启用", "isEnabled");
        words.put("是否有效", "isValid");
        words.put("是否成功", "isSuccess");
        words.put("创建", "create");
        words.put("新增", "add");
        words.put("添加", "add");
        words.put("保存", "save");
        words.put("更新", "update");
        words.put("修改", "update");
        words.put("删除", "delete");
        words.put("移除", "remove");
        words.put("查询", "query");
        words.put("搜索", "search");
        words.put("获取", "get");
        words.put("设置", "set");
        words.put("列表", "list");
        words.put("分页", "page");
        words.put("详情", "detail");
        words.put("数量", "count");
        words.put("总数", "total");
        words.put("大小", "size");
        words.put("页码", "pageNum");
        words.put("页数", "pageCount");
        words.put("当前", "current");
        words.put("时间", "time");
        words.put("日期", "date");
        words.put("状态", "status");
        words.put("类型", "type");
        words.put("名称", "name");
        words.put("标题", "title");
        words.put("内容", "content");
        words.put("描述", "description");
        words.put("备注", "remark");
        words.put("地址", "address");
        words.put("路径", "path");
        words.put("链接", "url");
        words.put("图片", "image");
        words.put("文件", "file");
        words.put("目录", "directory");
        words.put("用户", "user");
        words.put("角色", "role");
        words.put("权限", "permission");
        words.put("菜单", "menu");
        words.put("部门", "department");
        words.put("组织", "organization");
        words.put("订单", "order");
        words.put("商品", "product");
        words.put("产品", "product");
        words.put("支付", "payment");
        words.put("金额", "amount");
        words.put("价格", "price");
        words.put("余额", "balance");
        words.put("任务", "task");
        words.put("消息", "message");
        words.put("通知", "notice");
        words.put("配置", "config");
        words.put("参数", "parameter");
        words.put("请求", "request");
        words.put("响应", "response");
        words.put("结果", "result");
        words.put("数据", "data");
        words.put("缓存", "cache");
        words.put("令牌", "token");
        words.put("主键", "id");
        words.put("标识", "id");
        words.put("编号", "code");
        words.put("编码", "code");
        words.put("是否", "is");
        words.put("启用", "enable");
        words.put("禁用", "disable");
        words.put("成功", "success");
        words.put("失败", "fail");
        words.put("有效", "valid");
        words.put("默认", "default");
        words.put("排序", "sort");
        words.put("级别", "level");
        words.put("父级", "parent");
        words.put("子级", "child");
        words.put("创建人", "creator");
        words.put("更新人", "updater");
        words.put("作者", "author");
        return words;
    }

    private static Map<String, String> createEnglishWordOverrides() {
        Map<String, String> words = new LinkedHashMap<>();
        words.put("creation", "create");
        words.put("created", "create");
        words.put("creator", "creator");
        words.put("modification", "update");
        words.put("modified", "update");
        words.put("update", "update");
        words.put("updated", "update");
        words.put("deletion", "delete");
        words.put("deleted", "delete");
        words.put("removal", "remove");
        words.put("removed", "remove");
        words.put("querying", "query");
        words.put("searching", "search");
        words.put("registration", "register");
        words.put("registered", "register");
        words.put("expiration", "expire");
        words.put("expired", "expire");
        words.put("enabled", "enable");
        words.put("disabled", "disable");
        words.put("successful", "success");
        words.put("validity", "valid");
        return words;
    }
}
