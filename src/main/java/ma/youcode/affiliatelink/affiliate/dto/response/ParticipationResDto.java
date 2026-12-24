package ma.youcode.affiliatelink.affiliate.dto.response;

public record ParticipationResDto(
        Long id,
        Long publisherId,
        Long campaignId,
        String affiliateLink
) {
}
