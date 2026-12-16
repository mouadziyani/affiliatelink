package ma.youcode.affiliatelink.affiliate.dto.response;

import java.math.BigDecimal;

public record ParticipationStatsDto(
        Long participationId,
        Long campaignId,
        long billableClicks,
        long nonBillableClicks,
        long conversions,
        BigDecimal pending,
        BigDecimal validated,
        BigDecimal refused
) {
}