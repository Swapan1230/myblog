package com.swapanbhowmik.myblog.identity;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Stores the owner's account. ADMIN_PASSWORD is the source of truth, so changing it resets the account. */
@Component
class Users implements ApplicationRunner {
    private final JdbcClient db;
    private final IdentityProperties properties;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(12);
    private final String unknownUserHash = encoder.encode("no such user");

    Users(JdbcClient db, IdentityProperties properties) {
        this.db = db;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        var admin = properties.admin();
        if (passwordMatches(admin.username(), admin.password())) {
            return;
        }
        db.sql("""
                insert into users (username, password_hash) values (:username, :hash)
                on conflict (username) do update set password_hash = excluded.password_hash, updated_at = now()
                """)
                .param("username", admin.username())
                .param("hash", encoder.encode(admin.password()))
                .update();
    }

    /** Checks a hash even for an unknown name, so response time does not reveal which names exist. */
    boolean passwordMatches(String username, String password) {
        var hash = db.sql("select password_hash from users where username = :username")
                .param("username", username)
                .query(String.class)
                .optional();
        return encoder.matches(password, hash.orElse(unknownUserHash)) && hash.isPresent();
    }
}
