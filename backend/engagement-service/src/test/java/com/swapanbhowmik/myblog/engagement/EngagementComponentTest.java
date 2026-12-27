package com.swapanbhowmik.myblog.engagement;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "MAX_SUBMISSIONS=3")
@AutoConfigureMockMvc
@Import(PostgresContainer.class)
class EngagementComponentTest {
    private static final AtomicInteger VISITORS = new AtomicInteger();
    private static final HttpServer CONTENT_STUB = startContentStub();

    @Autowired
    MockMvc http;

    @Autowired
    JdbcClient db;

    private String visitor;

    @DynamicPropertySource
    static void contentAddress(DynamicPropertyRegistry registry) {
        registry.add("CONTENT_URL", () -> "http://localhost:" + CONTENT_STUB.getAddress().getPort());
    }

    @AfterAll
    static void stopContentStub() {
        CONTENT_STUB.stop(0);
    }

    @BeforeEach
    void startClean() {
        db.sql("delete from comments").update();
        db.sql("delete from messages").update();
        visitor = "10.0.1." + VISITORS.incrementAndGet();
    }

    @Test
    void commentsAppearOnlyAfterApproval() throws Exception {
        comment("hello", "Nice post", "").andExpect(status().isAccepted());
        http.perform(get("/api/engagement/comments").param("postSlug", "hello"))
                .andExpect(jsonPath("$", hasSize(0)));

        var pending = http.perform(get("/api/engagement/admin/comments").with(jwt()))
                .andExpect(jsonPath("$[0].postTitle").value("Hello"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String id = JsonPath.read(pending, "$[0].id");
        http.perform(post("/api/engagement/admin/comments/" + id + "/approve").with(jwt()))
                .andExpect(status().isNoContent());

        http.perform(get("/api/engagement/comments").param("postSlug", "hello"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].body").value("Nice post"));
    }

    @Test
    void aCommentNeedsAPublishedPost() throws Exception {
        comment("missing", "Hi", "").andExpect(status().isNotFound());
    }

    @Test
    void aContentOutageIsReportedAsTemporary() throws Exception {
        comment("broken", "Hi", "").andExpect(status().isServiceUnavailable());
    }

    @Test
    void botsAreIgnoredQuietly() throws Exception {
        comment("hello", "Buy now", "http://spam.example").andExpect(status().isAccepted());
        http.perform(get("/api/engagement/admin/comments").with(jwt())).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void oneVisitorCannotFloodTheForms() throws Exception {
        for (int i = 0; i < 3; i++) {
            comment("hello", "Hi", "").andExpect(status().isAccepted());
        }
        comment("hello", "Hi", "").andExpect(status().isTooManyRequests());
    }

    @Test
    void messagesReachOnlyTheOwner() throws Exception {
        message("ada@example.com").andExpect(status().isAccepted());
        http.perform(get("/api/engagement/admin/messages")).andExpect(status().isUnauthorized());
        var inbox = http.perform(get("/api/engagement/admin/messages").with(jwt()))
                .andExpect(jsonPath("$[0].email").value("ada@example.com"))
                .andExpect(jsonPath("$[0].read").value(false))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String id = JsonPath.read(inbox, "$[0].id");
        http.perform(post("/api/engagement/admin/messages/" + id + "/read").with(jwt()))
                .andExpect(status().isNoContent());
        http.perform(delete("/api/engagement/admin/messages/" + id).with(jwt())).andExpect(status().isNoContent());
        http.perform(delete("/api/engagement/admin/messages/" + id).with(jwt())).andExpect(status().isNotFound());
    }

    @Test
    void anIncompleteEmailIsExplained() throws Exception {
        message("ada").andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.email").exists());
    }

    private ResultActions comment(String slug, String body, String website) throws Exception {
        return send(
                "/api/engagement/comments",
                "{\"postSlug\":\"%s\",\"author\":\"Ada\",\"body\":\"%s\",\"website\":\"%s\"}"
                        .formatted(slug, body, website));
    }

    private ResultActions message(String email) throws Exception {
        return send(
                "/api/engagement/messages",
                "{\"name\":\"Ada\",\"email\":\"%s\",\"body\":\"Hello\"}".formatted(email));
    }

    private ResultActions send(String path, String json) throws Exception {
        return http.perform(post(path)
                .with(request -> {
                    request.setRemoteAddr(visitor);
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private static HttpServer startContentStub() {
        try {
            var server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/api/content/posts/", exchange -> {
                var path = exchange.getRequestURI().getPath();
                var body = "{\"slug\":\"hello\",\"title\":\"Hello\",\"body\":\"ignored\"}".getBytes();
                int status = path.endsWith("/hello") ? 200 : path.endsWith("/broken") ? 500 : 404;
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, body.length);
                try (var out = exchange.getResponseBody()) {
                    out.write(body);
                }
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
