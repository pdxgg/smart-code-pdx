package com.example.codefavorites.naming;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

final class TencentTranslationClient {
    private static final String ENDPOINT = "https://tmt.tencentcloudapi.com";
    private static final String HOST = "tmt.tencentcloudapi.com";
    private static final String SERVICE = "tmt";
    private static final String ACTION = "TextTranslate";
    private static final String VERSION = "2018-03-21";
    private static final String REGION = "ap-guangzhou";
    private static final String ALGORITHM = "TC3-HMAC-SHA256";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneOffset.UTC);

    private final HttpClient httpClient;
    private final String secretId;
    private final String secretKey;
    private final int timeoutMillis;

    TencentTranslationClient(String secretId, String secretKey, int timeoutMillis) {
        this.secretId = secretId;
        this.secretKey = secretKey;
        this.timeoutMillis = timeoutMillis;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(timeoutMillis))
                .build();
    }

    TranslationResult translate(String text) throws TranslationException {
        return translate(text, "zh", "en");
    }

    TranslationResult translate(String text, String sourceLanguage, String targetLanguage) throws TranslationException {
        try {
            Instant now = Instant.now();
            long timestamp = now.getEpochSecond();
            String payload = createPayload(text, sourceLanguage, targetLanguage);
            String authorization = createAuthorization(payload, timestamp, now);

            HttpRequest request = HttpRequest.newBuilder(URI.create(ENDPOINT))
                    .timeout(Duration.ofMillis(timeoutMillis))
                    .header("Authorization", authorization)
                    .header("Content-Type", "application/json; charset=utf-8")
                    .header("X-TC-Action", ACTION)
                    .header("X-TC-Timestamp", String.valueOf(timestamp))
                    .header("X-TC-Version", VERSION)
                    .header("X-TC-Region", REGION)
                    .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new TranslationException("腾讯翻译 HTTP " + response.statusCode());
            }
            String body = response.body();
            if (body.contains("\"Error\"")) {
                String message = tryExtract(body, "Message", "腾讯翻译返回错误");
                throw new TranslationException("腾讯翻译失败：" + message);
            }
            String translated = JsonValueExtractor.extractString(body, "TargetText").trim();
            if (translated.isBlank()) {
                throw new TranslationException("腾讯翻译结果为空");
            }
            return new TranslationResult("腾讯翻译", translated);
        } catch (TranslationException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new TranslationException("腾讯翻译请求失败：" + exception.getMessage(), exception);
        }
    }

    private String createAuthorization(String payload, long timestamp, Instant now) throws TranslationException {
        String date = DATE_FORMATTER.format(now);
        String hashedRequestPayload = TranslationCrypto.sha256Hex(payload);
        String canonicalHeaders = "content-type:application/json; charset=utf-8\nhost:" + HOST + "\n";
        String signedHeaders = "content-type;host";
        String canonicalRequest = "POST\n/\n\n"
                + canonicalHeaders
                + "\n"
                + signedHeaders
                + "\n"
                + hashedRequestPayload;

        String credentialScope = date + "/" + SERVICE + "/tc3_request";
        String stringToSign = ALGORITHM + "\n"
                + timestamp + "\n"
                + credentialScope + "\n"
                + TranslationCrypto.sha256Hex(canonicalRequest);

        byte[] secretDate = TranslationCrypto.hmacSha256(("TC3" + secretKey).getBytes(StandardCharsets.UTF_8), date);
        byte[] secretService = TranslationCrypto.hmacSha256(secretDate, SERVICE);
        byte[] secretSigning = TranslationCrypto.hmacSha256(secretService, "tc3_request");
        String signature = TranslationCrypto.hmacSha256Hex(secretSigning, stringToSign);

        return ALGORITHM
                + " Credential=" + secretId + "/" + credentialScope
                + ", SignedHeaders=" + signedHeaders
                + ", Signature=" + signature;
    }

    private String createPayload(String text, String sourceLanguage, String targetLanguage) {
        return "{"
                + "\"SourceText\":\"" + escapeJson(text) + "\","
                + "\"Source\":\"" + escapeJson(sourceLanguage) + "\","
                + "\"Target\":\"" + escapeJson(targetLanguage) + "\","
                + "\"ProjectId\":0"
                + "}";
    }

    private String escapeJson(String value) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '"' -> builder.append("\\\"");
                case '\\' -> builder.append("\\\\");
                case '\b' -> builder.append("\\b");
                case '\f' -> builder.append("\\f");
                case '\n' -> builder.append("\\n");
                case '\r' -> builder.append("\\r");
                case '\t' -> builder.append("\\t");
                default -> {
                    if (ch < 0x20) {
                        builder.append(String.format("\\u%04x", (int) ch));
                    } else {
                        builder.append(ch);
                    }
                }
            }
        }
        return builder.toString();
    }

    private String tryExtract(String body, String key, String fallback) {
        try {
            return JsonValueExtractor.extractString(body, key);
        } catch (TranslationException ignored) {
            return fallback;
        }
    }
}
