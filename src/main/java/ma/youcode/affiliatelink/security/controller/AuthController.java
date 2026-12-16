package ma.youcode.affiliatelink.security.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.profile.entity.Publisher;
import ma.youcode.affiliatelink.security.dto.request.LoginReqDto;
import ma.youcode.affiliatelink.security.dto.request.RefreshTokenReqDto;
import ma.youcode.affiliatelink.security.dto.request.RegisterAdvertiserReqDto;
import ma.youcode.affiliatelink.security.dto.request.RegisterPublisherReqDto;
import ma.youcode.affiliatelink.security.dto.response.AuthResDto;
import ma.youcode.affiliatelink.security.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @PostMapping("/register/advertiser")
    @ResponseStatus(HttpStatus.CREATED)
    public void registerAdvertiser(@Valid @RequestBody RegisterAdvertiserReqDto dto) {
        authService.registerAdvertiser(dto);
    }

    @PostMapping("/register/publisher")
    @ResponseStatus(HttpStatus.CREATED)
    public void registerPublisher(@Valid @RequestBody RegisterPublisherReqDto dto) {
        authService.registerPublisher(dto);
    }

    @PostMapping("/login")
    public AuthResDto login(@Valid @RequestBody LoginReqDto dto) {
        return authService.login(dto);
    }

    @PostMapping("/refresh")
    public AuthResDto refresh(@Valid @RequestBody RefreshTokenReqDto dto) {
        return authService.refresh(dto);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshTokenReqDto dto) {
        authService.logout(dto);
    }

}
