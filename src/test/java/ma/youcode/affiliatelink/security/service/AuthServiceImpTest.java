package ma.youcode.affiliatelink.security.service;

import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.security.dto.request.LoginReqDto;
import ma.youcode.affiliatelink.security.dto.request.RefreshTokenReqDto;
import ma.youcode.affiliatelink.security.dto.request.RegisterAdvertiserReqDto;
import ma.youcode.affiliatelink.security.dto.request.RegisterPublisherReqDto;
import ma.youcode.affiliatelink.security.dto.response.AuthResDto;
import ma.youcode.affiliatelink.security.entity.RefreshToken;
import ma.youcode.affiliatelink.security.entity.UserAccount;
import ma.youcode.affiliatelink.security.enums.Role;
import ma.youcode.affiliatelink.security.repository.UserAccountRepository;
import ma.youcode.affiliatelink.security.service.impl.AuthServiceImp;
import ma.youcode.affiliatelink.security.service.inter.JwtService;
import ma.youcode.affiliatelink.security.service.inter.RefreshTokenService;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImpTest {

    @Mock
    private UserAccountRepository userRepository;
    @Mock
    private RefreshTokenService refreshTokenService;
    @Mock
    private JwtService jwtService;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private ProfileApi profileApi;
    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthServiceImp authService;

    private final RegisterAdvertiserReqDto advertiser =
            new RegisterAdvertiserReqDto("salma@brand.ma", "Secret123!", "Brand", "beauty", "https://brand.ma");
    private final RegisterPublisherReqDto publisher = new RegisterPublisherReqDto(
            "nora@pub.ma", "Secret123!", "Nora", "Alami", "BEAUTY", "bio", "Morocco");

    private UserAccount account(Role role) {
        return UserAccount.builder().id(1L).email("salma@brand.ma").password("hash").role(role).profileId(10L).build();
    }

    private RefreshToken refreshToken(String value, UserAccount user) {
        RefreshToken token = new RefreshToken();
        token.setToken(value);
        token.setUser(user);
        return token;
    }

    @Test
    void registerAdvertiser_newEmail_storesHashedPasswordOnly() {
        when(userRepository.existsByEmail("salma@brand.ma")).thenReturn(false);
        when(profileApi.createAdvertiser("salma@brand.ma", "Brand", "beauty", "https://brand.ma")).thenReturn(10L);
        when(passwordEncoder.encode("Secret123!")).thenReturn("$2a$hash");

        authService.registerAdvertiser(advertiser);

        ArgumentCaptor<UserAccount> saved = ArgumentCaptor.forClass(UserAccount.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getPassword()).isEqualTo("$2a$hash").isNotEqualTo("Secret123!");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.ADVERTISER);
        assertThat(saved.getValue().getProfileId()).isEqualTo(10L);
    }

    @Test
    void registerAdvertiser_emailAlreadyUsed_createsNothing() {
        when(userRepository.existsByEmail("salma@brand.ma")).thenReturn(true);

        assertThatThrownBy(() -> authService.registerAdvertiser(advertiser)).isInstanceOf(ConflictException.class);
        verifyNoInteractions(profileApi);
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerPublisher_newEmail_createsPublisherAccount() {
        when(userRepository.existsByEmail("nora@pub.ma")).thenReturn(false);
        when(profileApi.createPublisher("nora@pub.ma", "Nora", "Alami", "BEAUTY", "bio", "Morocco")).thenReturn(20L);
        when(passwordEncoder.encode("Secret123!")).thenReturn("$2a$hash");

        authService.registerPublisher(publisher);

        ArgumentCaptor<UserAccount> saved = ArgumentCaptor.forClass(UserAccount.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getRole()).isEqualTo(Role.PUBLISHER);
    }

    @Test
    void registerPublisher_emailAlreadyUsed_throwsConflict() {
        when(userRepository.existsByEmail("nora@pub.ma")).thenReturn(true);

        assertThatThrownBy(() -> authService.registerPublisher(publisher)).isInstanceOf(ConflictException.class);
    }

    @Test
    void login_validCredentials_returnsBothTokens() {
        UserAccount user = account(Role.ADVERTISER);
        when(userRepository.findByEmail("salma@brand.ma")).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(user)).thenReturn("access");
        when(refreshTokenService.create(user)).thenReturn(refreshToken("refresh", user));

        AuthResDto result = authService.login(new LoginReqDto("salma@brand.ma", "Secret123!"));

        assertThat(result.accessToken()).isEqualTo("access");
        assertThat(result.refreshToken()).isEqualTo("refresh");
        assertThat(result.tokenType()).isEqualTo("Bearer");
    }

    @Test
    void login_badPassword_issuesNoToken() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.login(new LoginReqDto("salma@brand.ma", "wrong")))
                .isInstanceOf(BadCredentialsException.class);
        verifyNoInteractions(jwtService, refreshTokenService);
    }

    @Test
    void login_inactiveAccount_issuesNoToken() {
        when(authenticationManager.authenticate(any())).thenThrow(new DisabledException("User is disabled"));

        assertThatThrownBy(() -> authService.login(new LoginReqDto("nora@pub.ma", "Secret123!")))
                .isInstanceOf(DisabledException.class);
        verifyNoInteractions(jwtService, refreshTokenService);
    }

    @Test
    void refresh_validToken_revokesOldAndReturnsNewPair() {
        UserAccount user = account(Role.ADVERTISER);
        RefreshToken old = refreshToken("old", user);
        when(refreshTokenService.verify("old")).thenReturn(old);
        when(profileApi.isActive(10L)).thenReturn(true);
        when(jwtService.generateAccessToken(user)).thenReturn("new-access");
        when(refreshTokenService.create(user)).thenReturn(refreshToken("new-refresh", user));

        AuthResDto result = authService.refresh(new RefreshTokenReqDto("old"));

        assertThat(old.isRevoked()).isTrue();
        assertThat(result.refreshToken()).isEqualTo("new-refresh");
    }

    @Test
    void refresh_admin_skipsProfileCheck() {
        UserAccount admin = account(Role.ADMIN);
        when(refreshTokenService.verify("old")).thenReturn(refreshToken("old", admin));
        when(jwtService.generateAccessToken(admin)).thenReturn("new-access");
        when(refreshTokenService.create(admin)).thenReturn(refreshToken("new-refresh", admin));

        assertThat(authService.refresh(new RefreshTokenReqDto("old")).accessToken()).isEqualTo("new-access");
        verifyNoInteractions(profileApi);
    }

    @Test
    void refresh_revokedOrExpiredToken_isRefused() {
        when(refreshTokenService.verify("used")).thenThrow(new BadCredentialsException("Invalid refresh token"));

        assertThatThrownBy(() -> authService.refresh(new RefreshTokenReqDto("used")))
                .isInstanceOf(BadCredentialsException.class);
        verifyNoInteractions(jwtService);
    }

    @Test
    void refresh_suspendedAccount_isRefused() {
        UserAccount user = account(Role.PUBLISHER);
        when(refreshTokenService.verify("old")).thenReturn(refreshToken("old", user));
        when(profileApi.isActive(10L)).thenReturn(false);

        assertThatThrownBy(() -> authService.refresh(new RefreshTokenReqDto("old")))
                .isInstanceOf(DisabledException.class);
        verifyNoInteractions(jwtService);
    }

    @Test
    void logout_revokesRefreshToken() {
        authService.logout(new RefreshTokenReqDto("refresh"));

        verify(refreshTokenService).revoke("refresh");
    }
}
