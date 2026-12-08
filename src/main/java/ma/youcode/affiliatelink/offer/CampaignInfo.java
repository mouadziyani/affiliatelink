package ma.youcode.affiliatelink.offer;

import java.math.BigDecimal;

public record CampaignInfo(
        Long id,
        Long advertiserId,
        String landingUrl,
        String status,
        String payoutModel,
        BigDecimal payoutValue,
        BigDecimal budget
) {
    public boolean isActive() {
        return "ACTIVE".equals(status);
    }
}