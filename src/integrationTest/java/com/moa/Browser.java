package com.moa;

import java.io.IOException;
import java.net.CookieManager;
import java.net.HttpCookie;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

public final class Browser implements AutoCloseable {

    private final CookieManager cookies = new CookieManager();
    private final HttpClient client = HttpClient.newBuilder().cookieHandler(cookies).build();

    public HttpResponse<String> get(int port, String path) throws IOException, InterruptedException {
        return client.send(request(port, path).build(), BodyHandlers.ofString());
    }

    public HttpResponse<String> signUp(int port, String json) throws IOException, InterruptedException {
        return post(port, "/api/v1/users", "application/json", json);
    }

    public HttpResponse<String> login(int port, String loginId, String password)
            throws IOException, InterruptedException {
        return post(port, "/api/v1/login", "application/x-www-form-urlencoded",
                "loginId=" + encode(loginId) + "&password=" + encode(password));
    }

    public HttpResponse<String> logout(int port) throws IOException, InterruptedException {
        return post(port, "/api/v1/logout", "application/x-www-form-urlencoded", "");
    }

    public HttpResponse<String> postWithoutCsrfToken(int port, String path) throws IOException, InterruptedException {
        return client.send(request(port, path).POST(BodyPublishers.noBody()).build(), BodyHandlers.ofString());
    }

    public Optional<String> sessionId() {
        return cookie("SESSION");
    }

    public void useSessionId(String value) {
        var cookie = new HttpCookie("SESSION", value);
        cookie.setPath("/");
        cookie.setVersion(0);
        cookies.getCookieStore().add(URI.create("http://localhost"), cookie);
    }

    @Override
    public void close() {
        client.close();
    }

    private HttpResponse<String> post(int port, String path, String contentType, String body)
            throws IOException, InterruptedException {
        if (cookie("XSRF-TOKEN").isEmpty()) {
            get(port, "/actuator/health");
        }
        var request = request(port, path)
                .header("Content-Type", contentType)
                .header("X-XSRF-TOKEN", cookie("XSRF-TOKEN").orElseThrow())
                .POST(BodyPublishers.ofString(body));
        return client.send(request.build(), BodyHandlers.ofString());
    }

    private Optional<String> cookie(String name) {
        return cookies.getCookieStore().getCookies().stream()
                .filter(cookie -> cookie.getName().equals(name))
                .map(HttpCookie::getValue)
                .findFirst();
    }

    private static HttpRequest.Builder request(int port, String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
