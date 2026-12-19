package ma.youcode.affiliatelink.security.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
import ma.youcode.affiliatelink.security.service.inter.AuthService;
import ma.youcode.affiliatelink.security.service.inter.JwtService;
import ma.youcode.affiliatelink.security.service.inter.RefreshTokenService;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImp implements AuthService {
    private final UserAccountRepository userRepository;
    private final RefreshTokenService refreshTokenService;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final ProfileApi profileApi;
    private final AuthenticationManager authenticationManager;

    @Override
    @Transactional
    public void registerAdvertiser(RegisterAdvertiserReqDto dto) {
        if (userRepository.existsByEmail(dto.email())) {
            throw new ConflictException("Email is already in use");
        }
        Long profileId = profileApi.createAdvertiser(
                dto.email(), dto.companyName(), dto.sector(), dto.website());

        saveAccount(dto.email(), dto.password(), Role.ADVERTISER, profileId);
        log.info("Advertiser account created for profile {}", profileId);
    }

    @Override
    @Transactional
    public void registerPublisher(RegisterPublisherReqDto dto) {
        if (userRepository.existsByEmail(dto.email())) {
            throw new ConflictException("Email is already in use");
        }
        Long profileId = profileApi.createPublisher(
                dto.email(), dto.firstName(), dto.lastName(), dto.niche(), dto.bio(), dto.country());

        saveAccount(dto.email(), dto.password(), Role.PUBLISHER, profileId);
        log.info("Publisher account created for profile {}", profileId);
    }

    @Override
    @Transactional
    public AuthResDto login(LoginReqDto dto) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(dto.email(), dto.password()));

        UserAccount user = userRepository.findByEmail(dto.email()).orElseThrow();
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = refreshTokenService.create(user).getToken();
        log.info("Account {} logged in", user.getId());
        return new AuthResDto(accessToken, refreshToken, "Bearer");
    }

    @Override
    @Transactional
    public AuthResDto refresh(RefreshTokenReqDto dto) {
        RefreshToken oldToken = refreshTokenService.verify(dto.refreshToken());
        oldToken.setRevoked(true);
        UserAccount user = oldToken.getUser();

        if (user.getRole() != Role.ADMIN && !profileApi.isActive(user.getProfileId())) {
            log.warn("Refresh refused: account {} is not active", user.getId());
            throw new DisabledException("Account is not active");
        }
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = refreshTokenService.create(user).getToken();
        return new AuthResDto(accessToken, refreshToken, "Bearer");
    }

    @Override
    @Transactional
    public void logout(RefreshTokenReqDto dto) {
        log.info("Refresh token revoked (logout)");
        refreshTokenService.revoke(dto.refreshToken());
    }

    private void saveAccount(String email, String rawPassword, Role role, Long profileId) {
        UserAccount account = UserAccount.builder()
                .email(email)
                .password(passwordEncoder.encode(rawPassword))
                .role(role)
                .profileId(profileId)
                .build();
        userRepository.save(account);
    }
}
