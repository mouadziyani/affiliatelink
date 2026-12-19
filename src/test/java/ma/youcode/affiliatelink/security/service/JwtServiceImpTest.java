package ma.youcode.affiliatelink.security.service;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import ma.youcode.affiliatelink.security.entity.UserAccount;
import ma.youcode.affiliatelink.security.enums.Role;
import ma.youcode.affiliatelink.security.service.impl.JwtServiceImp;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.time.Instant;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// mêmes encodeur / décodeur que JwtConfig, avec une clé de test
class JwtServiceImpTest {

    private final SecretKey key = key("test-secret-key-with-at-least-32-bytes!!");
    private final JwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
    private final JwtServiceImp jwtService = new JwtServiceImp(new NimbusJwtEncoder(new ImmutableSecret<>(key)), 15);

    private static SecretKey key(String secret) {
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    private UserAccount account(Long profileId) {
        return UserAccount.builder().id(1L).email("salma@brand.ma").password("hash")
                .role(Role.ADVERTISER).profileId(profileId).build();
    }

    @Test
    void generateAccessToken_containsIdRoleProfileButNoEmail() {
        Jwt jwt = decoder.decode(jwtService.generateAccessToken(account(10L)));

        assertThat(jwt.getSubject()).isEqualTo("1");
        assertThat(jwt.getClaimAsString("role")).isEqualTo("ADVERTISER");
        assertThat(jwt.getClaimAsString("profileId")).isEqualTo("10");
        assertThat(jwt.getClaims()).doesNotContainKey("email");
    }

    @Test
    void generateAccessToken_expiresAfter15Minutes() {
        Jwt jwt = decoder.decode(jwtService.generateAccessToken(account(10L)));

        assertThat(ChronoUnit.MINUTES.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(15);
    }

    @Test
    void generateAccessToken_adminWithoutProfile_hasNoProfileClaim() {
        UserAccount admin = UserAccount.builder().id(2L).role(Role.ADMIN).build();

        assertThat(decoder.decode(jwtService.generateAccessToken(admin)).getClaims()).doesNotContainKey("profileId");
    }

    @Test
    void decode_tokenSignedWithAnotherKey_isRejected() {
        JwtServiceImp forger = new JwtServiceImp(
                new NimbusJwtEncoder(new ImmutableSecret<>(key("another-secret-key-of-32-bytes-long!!!!"))), 15);
        String forged = forger.generateAccessToken(account(10L));

        assertThatThrownBy(() -> decoder.decode(forged)).isInstanceOf(JwtException.class);
    }

    @Test
    void decode_expiredToken_isRejected() {
        // token émis il y a 1 h et expiré il y a 10 min (au-delà des 60 s de tolérance)
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("1")
                .issuedAt(now.minus(1, ChronoUnit.HOURS))
                .expiresAt(now.minus(10, ChronoUnit.MINUTES))
                .claim("role", "ADVERTISER")
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = new NimbusJwtEncoder(new ImmutableSecret<>(key))
                .encode(JwtEncoderParameters.from(header, claims))
                .getTokenValue();

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }
}
