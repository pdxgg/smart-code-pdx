package com.example.codefavorites.naming;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

final class YoudaoTranslationClient {
    private static final String ENDPOINT = "https://openapi.youdao.com/api";

    private final HttpClient httpClient;
    private final String appId;
    private final String appSecret;
    private final int timeoutMillis;

    YoudaoTranslationClient(String appId, String appSecret, int timeoutMillis) {
        this.appId = appId;
        this.appSecret = appSecret;
        this.timeoutMillis = timeoutMillis;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(timeoutMillis))
                .build();
    }

    TranslationResult translate(String text) throws TranslationException {
        return translate(text, "zh-CHS", "en");
    }

    TranslationResult translate(String text, String sourceLanguage, String targetLanguage) throws TranslationException {
        try {
            String salt = UUID.randomUUID().toString();
            String curtime = String.valueOf(System.currentTimeMillis() / 1000);
            String sign = TranslationCrypto.sha256Hex(appId + truncate(text) + salt + curtime + appSecret);
            String form = "q=" + encode(text)
                    + "&from=" + encode(sourceLanguage)
                    + "&to=" + encode(targetLanguage)
                    + "&appKey=" + encode(appId)
                    + "&salt=" + encode(salt)
                    + "&sign=" + encode(sign)
                    + "&signType=v3"
                    + "&curtime=" + encode(curtime);

            HttpRequest request = HttpRequest.newBuilder(URI.create(ENDPOINT))
                    .timeout(Duration.ofMillis(timeoutMillis))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new TranslationException("有道翻译 HTTP " + response.statusCode());
            }

            String body = response.body();
            String errorCode = JsonValueExtractor.extractString(body, "errorCode");
            if (!"0".equals(errorCode)) {
                throw new TranslationException("有道翻译失败，错误码：" + errorCode);
            }

            String translated = JsonValueExtractor.extractFirstArrayString(body, "translation").trim();
            if (translated.isBlank()) {
                throw new TranslationException("有道翻译结果为空");
            }
            return new TranslationResult("有道翻译", translated);
        } catch (TranslationException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new TranslationException("有道翻译请求失败：" + exception.getMessage(), exception);
        }
    }

    private String truncate(String text) {
        if (text.length() <= 20) {
            return text;
        }
        return text.substring(0, 10) + text.length() + text.substring(text.length() - 10);
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
