package ma.youcode.affiliatelink.security.service.impl;

import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.security.entity.RefreshToken;
import ma.youcode.affiliatelink.security.entity.UserAccount;
import ma.youcode.affiliatelink.security.repository.RefreshTokenRepository;
import ma.youcode.affiliatelink.security.service.inter.RefreshTokenService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Slf4j
@Service
public class RefreshTokenServiceImp implements RefreshTokenService {
    private final RefreshTokenRepository repository;
    private final long refreshTokenDays;

    public RefreshTokenServiceImp(RefreshTokenRepository repository,
                                  @Value("${jwt.refresh-token-days}") long refreshTokenDays) {
        this.repository = repository;
        this.refreshTokenDays = refreshTokenDays;
    }

    @Override
    public RefreshToken create(UserAccount user){
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken(UUID.randomUUID().toString());
        refreshToken.setUser(user);
        refreshToken.setExpiresAt(Instant.now().plus(refreshTokenDays, ChronoUnit.DAYS));
        refreshToken.setRevoked(false);
        return  repository.save(refreshToken);
    }

    @Override
    public RefreshToken verify(String token){
        RefreshToken refreshToken = repository.findByToken(token)
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));
        if (refreshToken.isRevoked() || refreshToken.getExpiresAt().isBefore(Instant.now())) {
            log.warn("Refresh refused: token unknown, expired or revoked");
            throw new BadCredentialsException("Invalid refresh token");
        }
        return  refreshToken;
    }

    @Override
    public void revoke(String token){
        repository.findByToken(token).ifPresent(t->{
            t.setRevoked(true);
            repository.save(t);
        });
    }


}
