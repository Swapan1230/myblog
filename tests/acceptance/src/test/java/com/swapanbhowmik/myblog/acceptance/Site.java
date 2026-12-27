package com.swapanbhowmik.myblog.acceptance;

import com.jayway.jsonpath.JsonPath;
import java.io.IOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** One person using the site over HTTP. Each instance keeps its own cookies. */
final class Site {
    private static final String BASE_URL = setting("BASE_URL", "http://localhost:8080");

    record Answer(int status, String body) {
        <T> T read(String path) {
            return JsonPath.read(body, path);
        }
    }

    private final HttpClient http = HttpClient.newBuilder()
            .cookieHandler(new CookieManager())
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    static Site visitor() {
        return new Site();
    }

    static Site owner() {
        var site = new Site();
        var answer = site.signIn(setting("ADMIN_PASSWORD", "local-only-password"));
        if (answer.status() != 200) {
            throw new IllegalStateException("The owner could not sign in: " + answer);
        }
        return site;
    }

    Answer signIn(String password) {
        return send(
                "POST",
                "/api/identity/sign-in",
                "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(setting("ADMIN_USERNAME", "swapan"), password));
    }

    Answer get(String path) {
        return send("GET", path, null);
    }

    Answer send(String method, String path, String json) {
        var body = json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json);
        var request = HttpRequest.newBuilder(URI.create(BASE_URL + path))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .method(method, body)
                .build();
        try {
            var response = http.send(request, HttpResponse.BodyHandlers.ofString());
            return new Answer(response.statusCode(), response.body());
        } catch (IOException e) {
            throw new IllegalStateException("Is the site running at " + BASE_URL + "?", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    private static String setting(String name, String fallback) {
        var value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
