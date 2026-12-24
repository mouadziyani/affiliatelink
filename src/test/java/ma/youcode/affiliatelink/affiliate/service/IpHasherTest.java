package ma.youcode.affiliatelink.affiliate.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IpHasherTest {

    private final IpHasher hasher = new IpHasher(AffiliateTestData.properties("secret"));

    @Test
    void hash_sameIp_givesSameHashAndNeverTheIp() {
        String hash = hasher.hash("1.2.3.4");

        assertThat(hash).isEqualTo(hasher.hash("1.2.3.4")).hasSize(64).doesNotContain("1.2.3.4");
    }

    @Test
    void hash_differentIpOrSecret_givesDifferentHash() {
        assertThat(hasher.hash("1.2.3.4")).isNotEqualTo(hasher.hash("5.6.7.8"));
        assertThat(hasher.hash("1.2.3.4")).isNotEqualTo(new IpHasher(AffiliateTestData.properties("other")).hash("1.2.3.4"));
    }
}