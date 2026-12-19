package ma.youcode.affiliatelink.affiliate.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "affiliate")
public record AffiliateProperties(
        @NotBlank String linkBaseUrl,
        @NotBlank String ipHashSecret,
        @NotNull Duration attributionWindow,
        @NotNull Duration billableClickInterval,
        @Positive int postbackRateLimitPerMinute
) {
}