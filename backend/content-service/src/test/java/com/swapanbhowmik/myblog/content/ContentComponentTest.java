package com.swapanbhowmik.myblog.content;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresContainer.class)
class ContentComponentTest {
    private static final String ADMIN_POSTS = "/api/content/admin/posts";

    @Autowired
    MockMvc http;

    @Autowired
    JdbcClient db;

    @BeforeEach
    void removePosts() {
        db.sql("delete from posts").update();
    }

    @Test
    void draftsStayHiddenUntilPublished() throws Exception {
        var id = create("First post", "java");
        http.perform(get("/api/content/posts")).andExpect(jsonPath("$.items", hasSize(0)));
        http.perform(get("/api/content/posts/first-post")).andExpect(status().isNotFound());
        http.perform(get("/api/content/tags")).andExpect(jsonPath("$", hasSize(0)));

        publish(id);
        http.perform(get("/api/content/posts/first-post"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body").value("The body"));

        http.perform(asOwner(post(ADMIN_POSTS + "/" + id + "/unpublish"))).andExpect(status().isOk());
        http.perform(get("/api/content/posts/first-post")).andExpect(status().isNotFound());
    }

    @Test
    void searchTreatsPercentAsAPlainCharacter() throws Exception {
        publish(create("100% done", "java"));
        publish(create("Half done", "testing"));
        http.perform(get("/api/content/posts").param("q", "100%"))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].title").value("100% done"));
        http.perform(get("/api/content/posts").param("tag", "testing"))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].title").value("Half done"));
    }

    @Test
    void pagesAreCountedAndOddValuesAreCorrected() throws Exception {
        for (int i = 0; i < 3; i++) {
            publish(create("Post " + i, "java"));
        }
        http.perform(get("/api/content/posts").param("size", "2").param("page", "1"))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].title").value("Post 0"))
                .andExpect(jsonPath("$.pageCount").value(2));
        http.perform(get("/api/content/posts").param("size", "-5").param("page", "-1"))
                .andExpect(status().isOk());
    }

    @Test
    void twoPostsWithOneTitleGetDifferentAddresses() throws Exception {
        publish(create("Same title", "java"));
        publish(create("Same title", "java"));
        http.perform(get("/api/content/posts")).andExpect(jsonPath("$.items", hasSize(2)));
    }

    @Test
    void editingKeepsTheAddressAndDate() throws Exception {
        var id = create("Old title", "java");
        publish(id);
        http.perform(asOwner(put(ADMIN_POSTS + "/" + id)).content(body("New title", "Spring Boot")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("old-title"))
                .andExpect(jsonPath("$.tags[0]").value("spring-boot"))
                .andExpect(jsonPath("$.publishedAt").isNotEmpty());
    }

    @Test
    void deletingRemovesThePost() throws Exception {
        var id = create("Short lived", "java");
        http.perform(asOwner(delete(ADMIN_POSTS + "/" + id))).andExpect(status().isNoContent());
        http.perform(asOwner(delete(ADMIN_POSTS + "/" + id))).andExpect(status().isNotFound());
    }

    @Test
    void strangersCannotReachAdminAddresses() throws Exception {
        http.perform(get(ADMIN_POSTS)).andExpect(status().isUnauthorized());
        http.perform(post(ADMIN_POSTS).contentType(MediaType.APPLICATION_JSON).content(body("Hacked", "x")))
                .andExpect(status().isUnauthorized());
        http.perform(put("/api/content/admin/pages/about")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"Hacked\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void pagesCanBeEditedButNotInvented() throws Exception {
        http.perform(asOwner(put("/api/content/admin/pages/about")).content("{\"body\":\"New words\"}"))
                .andExpect(status().isOk());
        http.perform(get("/api/content/pages/about"))
                .andExpect(jsonPath("$.body").value("New words"));
        http.perform(asOwner(put("/api/content/admin/pages/other")).content("{\"body\":\"x\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void feedsListPublishedPostsAndEscapeTitles() throws Exception {
        create("Hidden draft", "java");
        publish(create("Cats & <dogs>", "java"));
        http.perform(get("/api/content/feed.xml"))
                .andExpect(content().string(containsString("Cats &amp; &lt;dogs")))
                .andExpect(content().string(not(containsString("Hidden draft"))));
        http.perform(get("/api/content/sitemap.xml"))
                .andExpect(content().string(containsString("/posts/cats-dogs</loc>")))
                .andExpect(content().string(not(containsString("hidden-draft"))));
    }

    @Test
    void badPostsAreExplained() throws Exception {
        http.perform(asOwner(post(ADMIN_POSTS)).content(body("", "java")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.title").value("Give the post a title"));
    }

    private String create(String title, String tag) throws Exception {
        var json = http.perform(asOwner(post(ADMIN_POSTS)).content(body(title, tag)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(json, "$.id");
    }

    private void publish(String id) throws Exception {
        http.perform(asOwner(post(ADMIN_POSTS + "/" + id + "/publish"))).andExpect(status().isOk());
    }

    private static MockHttpServletRequestBuilder asOwner(MockHttpServletRequestBuilder request) {
        return request.with(jwt().jwt(t -> t.subject("swapan"))).contentType(MediaType.APPLICATION_JSON);
    }

    private static String body(String title, String tag) {
        return "{\"title\":\"%s\",\"summary\":\"A summary\",\"body\":\"The body\",\"tags\":[\"%s\"]}"
                .formatted(title, tag);
    }
}
