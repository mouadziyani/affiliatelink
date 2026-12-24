package ma.youcode.affiliatelink.security.service.inter;

import ma.youcode.affiliatelink.security.entity.RefreshToken;
import ma.youcode.affiliatelink.security.entity.UserAccount;

public interface RefreshTokenService {
    RefreshToken create(UserAccount user);
    RefreshToken verify(String token);
    void revoke(String token);
}
