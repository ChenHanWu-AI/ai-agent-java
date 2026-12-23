package org.example.JAgentFlow.tool;

import org.springframework.stereotype.Component;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * 所有 Raj-main 工具共用的 HTTP 请求封装。
 */
@Component
public class RajHttpHelper {

    /**
     * 向 Raj-main 发 POST JSON 请求。
     *
     * @param baseUrl     Raj-main 地址
     * @param path        接口路径，如 /shoppingCart/add
     * @param cookie      浏览器传来的 RAJSESSIONID
     * @param requestBody JSON 请求体
     * @return {code, body}
     */
    public HttpResult post(String baseUrl, String path, String cookie, String requestBody) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(baseUrl + path);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setDoInput(true);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            conn.setRequestProperty("Content-Type", "application/json;charset=UTF-8");
            conn.setRequestProperty("Accept", "application/json, text/plain, */*");
            conn.setRequestProperty("Connection", "keep-alive");
            if (cookie != null && !cookie.isEmpty()) {
                conn.setRequestProperty("Cookie", cookie);
            }
            conn.setRequestProperty("User-Agent",
                    "Mozilla/5.0 (Linux; Android 6.0; Nexus 5 Build/MRA58N) AppleWebKit/537.36");
            conn.setRequestProperty("Origin", baseUrl);
            conn.setRequestProperty("Referer", baseUrl + "/front/index.html");

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = requestBody.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int code = conn.getResponseCode();
            String body = "";
            try {
                if (code >= 200 && code < 300) {
                    body = new String(conn.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                } else {
                    body = new String(conn.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
                }
            } catch (Exception ignored) {}

            System.out.println("  HTTP POST " + baseUrl + path + " → " + code + " (body:" + body.length() + ")");
            return new HttpResult(code, body);
        } catch (Exception e) {
            System.out.println("  HTTP POST " + baseUrl + path + " → ERROR: " + e.getMessage());
            return new HttpResult(-1, e.getMessage());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /**
     * 向 Raj-main 发 GET 请求（带 cookie）。
     */
    public HttpResult get(String baseUrl, String pathWithQuery, String cookie) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(baseUrl + pathWithQuery);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            conn.setRequestProperty("Accept", "application/json, text/plain, */*");
            if (cookie != null && !cookie.isEmpty()) {
                conn.setRequestProperty("Cookie", cookie);
            }
            conn.setRequestProperty("Origin", baseUrl);
            conn.setRequestProperty("Referer", baseUrl + "/front/index.html");

            int code = conn.getResponseCode();
            String body = "";
            try {
                if (code >= 200 && code < 300) {
                    body = new String(conn.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                } else {
                    body = new String(conn.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
                }
            } catch (Exception ignored) {}

            System.out.println("  HTTP GET " + baseUrl + pathWithQuery + " → " + code + " (body:" + body.length() + ")");
            return new HttpResult(code, body);
        } catch (Exception e) {
            System.out.println("  HTTP GET " + baseUrl + pathWithQuery + " → ERROR: " + e.getMessage());
            return new HttpResult(-1, e.getMessage());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /**
     * 向 Raj-main 发 DELETE 请求。
     */
    public HttpResult delete(String baseUrl, String path, String cookie) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(baseUrl + path);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("DELETE");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            conn.setRequestProperty("Accept", "application/json, text/plain, */*");
            if (cookie != null && !cookie.isEmpty()) {
                conn.setRequestProperty("Cookie", cookie);
            }
            conn.setRequestProperty("Origin", baseUrl);
            conn.setRequestProperty("Referer", baseUrl + "/front/index.html");

            int code = conn.getResponseCode();
            String body = "";
            try {
                if (code >= 200 && code < 300) {
                    body = new String(conn.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                } else {
                    body = new String(conn.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
                }
            } catch (Exception ignored) {}

            return new HttpResult(code, body);
        } catch (Exception e) {
            return new HttpResult(-1, e.getMessage());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public static class HttpResult {
        public final int code;
        public final String body;

        public HttpResult(int code, String body) {
            this.code = code;
            this.body = body;
        }

        public boolean isOk() { return code >= 200 && code < 300; }

        @Override
        public String toString() { return "HTTP " + code + ": " + body; }
    }
}
