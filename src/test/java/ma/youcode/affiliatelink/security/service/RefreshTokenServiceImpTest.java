package ma.youcode.affiliatelink.security.service;

import ma.youcode.affiliatelink.security.entity.RefreshToken;
import ma.youcode.affiliatelink.security.entity.UserAccount;
import ma.youcode.affiliatelink.security.repository.RefreshTokenRepository;
import ma.youcode.affiliatelink.security.service.impl.RefreshTokenServiceImp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceImpTest {

    @Mock
    private RefreshTokenRepository repository;

    private RefreshTokenServiceImp service;

    @BeforeEach
    void setUp() {
        service = new RefreshTokenServiceImp(repository, 7);
    }

    private RefreshToken token(Instant expiresAt, boolean revoked) {
        RefreshToken token = new RefreshToken();
        token.setToken("abc");
        token.setExpiresAt(expiresAt);
        token.setRevoked(revoked);
        return token;
    }

    @Test
    void create_newToken_validFor7DaysAndNotRevoked() {
        when(repository.save(any(RefreshToken.class))).thenAnswer(call -> call.getArgument(0));

        RefreshToken created = service.create(new UserAccount());

        assertThat(created.getToken()).isNotBlank();
        assertThat(created.isRevoked()).isFalse();
        assertThat(created.getExpiresAt()).isAfter(Instant.now().plus(6, ChronoUnit.DAYS));
    }

    @Test
    void verify_validToken_returnsIt() {
        RefreshToken valid = token(Instant.now().plus(1, ChronoUnit.DAYS), false);
        when(repository.findByToken("abc")).thenReturn(Optional.of(valid));

        assertThat(service.verify("abc")).isSameAs(valid);
    }

    @Test
    void verify_unknownToken_isRefused() {
        when(repository.findByToken("nope")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.verify("nope")).isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void verify_expiredToken_isRefused() {
        when(repository.findByToken("abc")).thenReturn(Optional.of(token(Instant.now().minusSeconds(1), false)));

        assertThatThrownBy(() -> service.verify("abc")).isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void verify_revokedToken_isRefused() {
        when(repository.findByToken("abc")).thenReturn(Optional.of(token(Instant.now().plus(1, ChronoUnit.DAYS), true)));

        assertThatThrownBy(() -> service.verify("abc")).isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void revoke_existingToken_marksItRevoked() {
        RefreshToken valid = token(Instant.now().plus(1, ChronoUnit.DAYS), false);
        when(repository.findByToken("abc")).thenReturn(Optional.of(valid));

        service.revoke("abc");

        assertThat(valid.isRevoked()).isTrue();
        verify(repository).save(valid);
    }

    @Test
    void revoke_unknownToken_doesNothing() {
        when(repository.findByToken("nope")).thenReturn(Optional.empty());

        service.revoke("nope");

        verify(repository, never()).save(any());
    }
}
