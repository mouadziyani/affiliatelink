package ma.youcode.affiliatelink.affiliate.dto.request;

import jakarta.validation.constraints.NotNull;

public record DecisionReqDto(
        @NotNull Boolean validate,
        String reason
) {
}