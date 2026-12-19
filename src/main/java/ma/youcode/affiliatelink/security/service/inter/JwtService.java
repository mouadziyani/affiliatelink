package ma.youcode.affiliatelink.security.service.inter;

import ma.youcode.affiliatelink.security.entity.UserAccount;

public interface JwtService {
    String generateAccessToken(UserAccount user);
}