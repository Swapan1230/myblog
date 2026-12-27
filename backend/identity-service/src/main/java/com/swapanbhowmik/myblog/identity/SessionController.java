package com.swapanbhowmik.myblog.identity;

import com.swapanbhowmik.myblog.platform.ApiException;
import com.swapanbhowmik.myblog.platform.RateLimiter;
import com.swapanbhowmik.myblog.platform.SessionCookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/identity")
class SessionController {

    record SignInRequest(
            @NotBlank(message = "Enter your username") @Size(max = 60) String username,
            @NotBlank(message = "Enter your password") @Size(max = 72) String password) {}

    record Owner(String username) {}

    private final Users users;
    private final SessionTokens.Issuer tokens;
    private final IdentityProperties properties;
    private final RateLimiter failures;

    SessionController(Users users, SessionTokens.Issuer tokens, IdentityProperties properties, Clock clock) {
        this.users = users;
        this.tokens = tokens;
        this.properties = properties;
        this.failures = new RateLimiter(
                properties.signIn().maxFailures(), properties.signIn().window(), clock);
    }

    @PostMapping("/sign-in")
    ResponseEntity<Owner> signIn(@Valid @RequestBody SignInRequest request, HttpServletRequest http) {
        var visitor = http.getRemoteAddr();
        // Each try is counted before the slow password check, so parallel guesses cannot slip past the limit.
        if (!failures.tryAcquire(visitor)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many wrong tries. Wait 15 minutes and try again.");
        }
        if (!users.passwordMatches(request.username(), request.password())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "That username and password don't match.");
        }
        failures.reset(visitor);
        var token = tokens.issue(request.username());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(token.value(), properties.session().lifetime()))
                .body(new Owner(request.username()));
    }

    @PostMapping("/sign-out")
    ResponseEntity<Void> signOut() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO))
                .build();
    }

    @GetMapping("/me")
    Owner me(@AuthenticationPrincipal Jwt jwt) {
        return new Owner(jwt.getSubject());
    }

    @GetMapping("/jwks.json")
    Map<String, Object> publicKeys() {
        return tokens.publicKeys();
    }

    private String cookie(String value, Duration maxAge) {
        return ResponseCookie.from(SessionCookie.NAME, value)
                .httpOnly(true)
                .secure(properties.session().secureCookie())
                .sameSite("Strict")
                .path("/api")
                .maxAge(maxAge)
                .build()
                .toString();
    }
}
