package ma.youcode.affiliatelink.security;

public record CurrentUser(
        Long accountId,
        Long profileId,
        String role
) {
}
