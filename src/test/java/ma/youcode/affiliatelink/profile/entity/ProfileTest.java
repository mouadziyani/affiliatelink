package ma.youcode.affiliatelink.profile.entity;

import ma.youcode.affiliatelink.profile.enums.ProfileStatue;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProfileTest {

    @Test
    void changeStatus_pendingToActive_isAllowed() {
        Advertiser advertiser = Advertiser.builder().status(ProfileStatue.PENDING).build();

        advertiser.changeStatus(ProfileStatue.ACTIVE);

        assertThat(advertiser.getStatus()).isEqualTo(ProfileStatue.ACTIVE);
    }

    @Test
    void changeStatus_activeToSuspendedAndBack_isAllowed() {
        Advertiser advertiser = Advertiser.builder().status(ProfileStatue.ACTIVE).build();

        advertiser.changeStatus(ProfileStatue.SUSPENDED);
        advertiser.changeStatus(ProfileStatue.ACTIVE);

        assertThat(advertiser.getStatus()).isEqualTo(ProfileStatue.ACTIVE);
    }

    @Test
    void changeStatus_pendingToSuspended_isRefused() {
        Advertiser advertiser = Advertiser.builder().status(ProfileStatue.PENDING).build();

        assertThatThrownBy(() -> advertiser.changeStatus(ProfileStatue.SUSPENDED))
                .isInstanceOf(IllegalStateException.class);
        assertThat(advertiser.getStatus()).isEqualTo(ProfileStatue.PENDING);
    }

    @Test
    void newProfile_isPendingByDefault() {
        Publisher publisher = new Publisher();

        assertThat(publisher.getStatus()).isEqualTo(ProfileStatue.PENDING);
    }

    @Test
    void publisher_fullName_joinsFirstAndLastName() {
        Publisher publisher = Publisher.builder().firstName("Nora").lastName("Alami").build();

        assertThat(publisher.getUserFullName()).isEqualTo("Nora Alami");
    }
}
