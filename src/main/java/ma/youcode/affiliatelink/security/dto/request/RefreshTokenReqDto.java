package ma.youcode.affiliatelink.security.dto.request;

import jakarta.validation.constraints.NotBlank;

public record RefreshTokenReqDto (@NotBlank String refreshToken) {
}
