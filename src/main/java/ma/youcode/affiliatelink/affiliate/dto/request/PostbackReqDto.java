package ma.youcode.affiliatelink.affiliate.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import ma.youcode.affiliatelink.affiliate.enums.ConversionType;

import java.math.BigDecimal;
import java.util.UUID;

public record PostbackReqDto(
        @NotNull UUID clickId,
        @NotBlank String orderId,
        @NotNull ConversionType type,
        BigDecimal orderAmount
) {
}