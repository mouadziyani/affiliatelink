package ma.youcode.affiliatelink.security.service.inter;

import ma.youcode.affiliatelink.security.dto.request.LoginReqDto;
import ma.youcode.affiliatelink.security.dto.request.RefreshTokenReqDto;
import ma.youcode.affiliatelink.security.dto.request.RegisterAdvertiserReqDto;
import ma.youcode.affiliatelink.security.dto.request.RegisterPublisherReqDto;
import ma.youcode.affiliatelink.security.dto.response.AuthResDto;

public interface AuthService {
    void registerAdvertiser(RegisterAdvertiserReqDto dto);
    void registerPublisher(RegisterPublisherReqDto dto);
    AuthResDto login(LoginReqDto dto);
    AuthResDto refresh(RefreshTokenReqDto dto);
    void logout(RefreshTokenReqDto dto);
}