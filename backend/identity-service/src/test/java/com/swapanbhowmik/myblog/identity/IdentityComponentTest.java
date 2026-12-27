package com.swapanbhowmik.myblog.identity;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.swapanbhowmik.myblog.platform.SessionCookie;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "ADMIN_PASSWORD=correct-horse-battery")
@AutoConfigureMockMvc
@Import(PostgresContainer.class)
class IdentityComponentTest {
    @Autowired
    MockMvc http;

    @Test
    void theRightPasswordStartsASession() throws Exception {
        var response = signIn("swapan", "correct-horse-battery", "10.0.0.1")
                .andExpect(status().isOk())
                .andExpect(header().string(
                                "Set-Cookie",
                                allOf(
                                        containsString("HttpOnly"),
                                        containsString("Secure"),
                                        containsString("SameSite=Strict"))))
                .andReturn()
                .getResponse();

        http.perform(get("/api/identity/me").cookie(response.getCookie(SessionCookie.NAME)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("swapan"));
    }

    @Test
    void aWrongPasswordAndAnUnknownNameGetTheSameAnswer() throws Exception {
        signIn("swapan", "wrong", "10.0.0.2").andExpect(status().isUnauthorized());
        signIn("nobody", "wrong", "10.0.0.2").andExpect(status().isUnauthorized());
    }

    @Test
    void fiveWrongTriesBlockOnlyThatVisitor() throws Exception {
        for (int i = 0; i < 5; i++) {
            signIn("swapan", "wrong", "10.0.0.3").andExpect(status().isUnauthorized());
        }
        signIn("swapan", "correct-horse-battery", "10.0.0.3").andExpect(status().isTooManyRequests());
        signIn("swapan", "correct-horse-battery", "10.0.0.4").andExpect(status().isOk());
    }

    @Test
    void aForgedSessionIsRefused() throws Exception {
        http.perform(get("/api/identity/me")).andExpect(status().isUnauthorized());
        http.perform(get("/api/identity/me").cookie(new Cookie(SessionCookie.NAME, "a.b.c")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void onlyThePublicKeyIsShared() throws Exception {
        http.perform(get("/api/identity/jwks.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys[0].n").exists())
                .andExpect(jsonPath("$.keys[0].d").doesNotExist());
    }

    @Test
    void missingFieldsAreNamed() throws Exception {
        signIn("", "", "10.0.0.5")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.fields.username").value("Enter your username"));
    }

    private ResultActions signIn(String username, String password, String visitor) throws Exception {
        return http.perform(post("/api/identity/sign-in")
                .with(request -> {
                    request.setRemoteAddr(visitor);
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)));
    }
}
