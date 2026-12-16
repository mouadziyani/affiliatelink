package ma.youcode.affiliatelink.affiliate.dto.response;

import ma.youcode.affiliatelink.affiliate.enums.CommissionStatus;

import java.math.BigDecimal;

public record CommissionResDto(
        Long id,
        Long campaignId,
        Long publisherId,
        BigDecimal amount,
        CommissionStatus status,
        String reason
) {
}