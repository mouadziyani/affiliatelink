package ma.youcode.affiliatelink.affiliate.dto.response;

import ma.youcode.affiliatelink.affiliate.enums.ConversionType;

import java.util.UUID;

public record ConversionResDto(
        Long id,
        UUID clickId,
        Long campaignId,
        String orderId,
        ConversionType type
) {
}