package com.swapanbhowmik.myblog.identity;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Signs session tokens. The other services check them with the public half of the key. */
@Configuration(proxyBeanMethods = false)
class SessionTokens {

    record Token(String value, Instant expiresAt) {}

    @Bean
    RSAKey signingKey(IdentityProperties properties) throws JOSEException {
        var pem = properties.session().privateKey();
        RSAKey key = pem == null || pem.isBlank()
                ? new RSAKeyGenerator(2048).generate()
                : JWK.parseFromPEMEncodedObjects(pem).toRSAKey();
        return new RSAKey.Builder(key).keyIDFromThumbprint().build();
    }

    @Bean
    JwtEncoder jwtEncoder(RSAKey key) {
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
    }

    @Bean
    JwtDecoder jwtDecoder(RSAKey key) throws JOSEException {
        return NimbusJwtDecoder.withPublicKey(key.toRSAPublicKey()).build();
    }

    @Bean
    Issuer issuer(JwtEncoder encoder, RSAKey key, IdentityProperties properties, Clock clock) {
        return new Issuer(encoder, key, properties, clock);
    }

    record Issuer(JwtEncoder encoder, RSAKey key, IdentityProperties properties, Clock clock) {
        Token issue(String username) {
            var now = clock.instant();
            var expires = now.plus(properties.session().lifetime());
            var claims = JwtClaimsSet.builder()
                    .issuer("my-blog")
                    .subject(username)
                    .issuedAt(now)
                    .expiresAt(expires)
                    .build();
            var header = JwsHeader.with(SignatureAlgorithm.RS256)
                    .keyId(key.getKeyID())
                    .build();
            return new Token(
                    encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue(), expires);
        }

        Map<String, Object> publicKeys() {
            return new JWKSet(key.toPublicJWK()).toJSONObject();
        }
    }
}
