package com.swapanbhowmik.myblog.identity;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.converter.RsaKeyConverters;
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
    RSAKey signingKey(IdentityProperties properties) throws JOSEException, GeneralSecurityException {
        var pem = properties.session().privateKey();
        RSAKey key = pem == null || pem.isBlank()
                ? new RSAKeyGenerator(2048).generate()
                : readKey(pem);
        return new RSAKey.Builder(key).keyIDFromThumbprint().build();
    }

    /** Reads a PKCS #8 key, which starts with BEGIN PRIVATE KEY. The public half is part of it. */
    static RSAKey readKey(String pem) throws GeneralSecurityException {
        var bytes = pem.getBytes(StandardCharsets.US_ASCII);
        var privateKey = (RSAPrivateCrtKey) RsaKeyConverters.pkcs8().convert(new ByteArrayInputStream(bytes));
        var publicKey = KeyFactory.getInstance("RSA")
                .generatePublic(new RSAPublicKeySpec(privateKey.getModulus(), privateKey.getPublicExponent()));
        return new RSAKey.Builder((RSAPublicKey) publicKey).privateKey(privateKey).build();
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
