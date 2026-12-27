package com.swapanbhowmik.myblog.platform;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.util.WebUtils;

/** The HttpOnly cookie that carries the owner's signed session token. */
public final class SessionCookie {

    public static final String NAME = "myblog_session";

    static final String[] PROTECTED_PATHS = {"/api/*/admin/**", "/api/identity/me"};

    private SessionCookie() {}

    /**
     * Reads the token only on protected paths. Otherwise an expired cookie would turn public pages
     * into 401 responses for the owner.
     */
    static final class TokenResolver implements BearerTokenResolver {
        private final AntPathMatcher paths = new AntPathMatcher();

        @Override
        public String resolve(HttpServletRequest request) {
            boolean isProtected =
                    Arrays.stream(PROTECTED_PATHS).anyMatch(p -> paths.match(p, request.getRequestURI()));
            if (!isProtected) {
                return null;
            }
            var cookie = WebUtils.getCookie(request, NAME);
            return cookie == null || cookie.getValue().isBlank() ? null : cookie.getValue();
        }
    }
}
