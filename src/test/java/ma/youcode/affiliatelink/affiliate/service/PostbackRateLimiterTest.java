package ma.youcode.affiliatelink.affiliate.service;

import ma.youcode.affiliatelink.shared.exception.TooManyRequestsException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class PostbackRateLimiterTest {

    private final PostbackRateLimiter limiter = new PostbackRateLimiter(AffiliateTestData.properties());

    @Test
    void check_underTheLimit_passes() {
        assertThatCode(() -> {
            limiter.check(10L);
            limiter.check(10L);
            limiter.check(10L);
        }).doesNotThrowAnyException();
    }

    @Test
    void check_overTheLimit_throws429WithRetryAfter() {
        limiter.check(10L);
        limiter.check(10L);
        limiter.check(10L);

        TooManyRequestsException error = catchThrowableOfType(TooManyRequestsException.class, () -> limiter.check(10L));

        assertThat(error).isNotNull();
        assertThat(error.getRetryAfterSeconds()).isBetween(1L, 60L);
    }

    @Test
    void check_limitIsPerAdvertiser() {
        limiter.check(10L);
        limiter.check(10L);
        limiter.check(10L);

        assertThatCode(() -> limiter.check(20L)).doesNotThrowAnyException();
    }
}
