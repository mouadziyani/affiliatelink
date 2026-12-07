package ma.youcode.affiliatelink.security.dto.response;

public record AuthResDto(
        String accessToken,
        String refreshToken,
        String tokenType
) {
}
