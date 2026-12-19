package ma.youcode.affiliatelink.security.controller;

import ma.youcode.affiliatelink.security.dto.request.LoginReqDto;
import ma.youcode.affiliatelink.security.dto.request.RefreshTokenReqDto;
import ma.youcode.affiliatelink.security.dto.request.RegisterAdvertiserReqDto;
import ma.youcode.affiliatelink.security.dto.request.RegisterPublisherReqDto;
import ma.youcode.affiliatelink.security.dto.response.AuthResDto;
import ma.youcode.affiliatelink.security.service.inter.AuthService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @Test
    void register_delegatesToService() {
        AuthController controller = new AuthController(authService);
        RegisterAdvertiserReqDto advertiser = new RegisterAdvertiserReqDto("a@b.ma", "Secret123!", "Brand", "beauty", "https://b.ma");
        RegisterPublisherReqDto publisher = new RegisterPublisherReqDto("n@p.ma", "Secret123!", "Nora", "Alami", "TECH", "bio", "MA");

        controller.registerAdvertiser(advertiser);
        controller.registerPublisher(publisher);

        verify(authService).registerAdvertiser(advertiser);
        verify(authService).registerPublisher(publisher);
    }

    @Test
    void login_refresh_logout_delegateToService() {
        AuthController controller = new AuthController(authService);
        LoginReqDto login = new LoginReqDto("a@b.ma", "Secret123!");
        RefreshTokenReqDto refresh = new RefreshTokenReqDto("refresh");
        AuthResDto tokens = new AuthResDto("access", "refresh", "Bearer");
        when(authService.login(login)).thenReturn(tokens);
        when(authService.refresh(refresh)).thenReturn(tokens);

        assertThat(controller.login(login)).isEqualTo(tokens);
        assertThat(controller.refresh(refresh)).isEqualTo(tokens);
        controller.logout(refresh);
        verify(authService).logout(refresh);
    }

    @Test
    void login_badCredentials_propagates() {
        LoginReqDto login = new LoginReqDto("a@b.ma", "wrong");
        when(authService.login(login)).thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> new AuthController(authService).login(login)).isInstanceOf(BadCredentialsException.class);
    }
}
