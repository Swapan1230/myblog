package com.swapanbhowmik.myblog.identity;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("myblog")
record IdentityProperties(@Valid Admin admin, Session session, SignIn signIn) {

    /** BCrypt reads at most 72 bytes, so longer passwords are refused. */
    record Admin(
            @NotBlank String username,
            @Size(min = 12, max = 72, message = "ADMIN_PASSWORD needs 12 to 72 characters") String password) {}

    record Session(Duration lifetime, boolean secureCookie, String privateKey) {}

    record SignIn(int maxFailures, Duration window) {}
}
