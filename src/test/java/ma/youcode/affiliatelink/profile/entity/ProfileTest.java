package ma.youcode.affiliatelink.profile.entity;

import ma.youcode.affiliatelink.profile.enums.ProfileStatue;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProfileTest {

    private Advertiser advertiserWithStatus(ProfileStatue status) {
        return Advertiser.builder()
                .email("ad@example.com")
                .companyName("Acme")
                .sector("tech")
                .website("https://acme.com")
                .status(status)
                .build();
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({"PENDING,ACTIVE", "ACTIVE,SUSPENDED", "SUSPENDED,ACTIVE"})
    void changeStatus_allowedTransition_updatesStatus(ProfileStatue from, ProfileStatue to) {
        Advertiser advertiser = advertiserWithStatus(from);

        advertiser.changeStatus(to);

        assertThat(advertiser.getStatus()).isEqualTo(to);
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({"PENDING,PENDING", "PENDING,SUSPENDED", "ACTIVE,PENDING", "ACTIVE,ACTIVE",
            "SUSPENDED,PENDING", "SUSPENDED,SUSPENDED"})
    void changeStatus_forbiddenTransition_throwsAndKeepsStatus(ProfileStatue from, ProfileStatue to) {
        Advertiser advertiser = advertiserWithStatus(from);

        assertThatThrownBy(() -> advertiser.changeStatus(to)).isInstanceOf(IllegalStateException.class);

        assertThat(advertiser.getStatus()).isEqualTo(from);
    }
}
