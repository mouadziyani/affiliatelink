package ma.youcode.affiliatelink.affiliate.dto.response;

import java.math.BigDecimal;

public record CampaignStatsDto(
        Long campaignId,
        String status,
        long billableClicks,
        long nonBillableClicks,
        long conversions,
        BigDecimal pending,
        BigDecimal validated,
        BigDecimal refused,
        BigDecimal engagedBudget,
        BigDecimal totalBudget
) {
}