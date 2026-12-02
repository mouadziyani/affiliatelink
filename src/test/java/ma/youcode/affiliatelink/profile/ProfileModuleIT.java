package ma.youcode.affiliatelink.profile;

import ma.youcode.affiliatelink.profile.dto.request.ProfileReqDto;
import ma.youcode.affiliatelink.profile.entity.Advertiser;
import ma.youcode.affiliatelink.profile.enums.ProfileStatue;
import ma.youcode.affiliatelink.profile.repository.AdvertiserRepository;
import ma.youcode.affiliatelink.profile.service.ProfileServices;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.modulith.test.AssertablePublishedEvents;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ApplicationModuleTest
class ProfileModuleIT {

    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private ProfileServices profileServices;

    @Autowired
    private AdvertiserRepository advertiserRepository;

    private Advertiser saveAdvertiser(ProfileStatue status) {
        String id = UUID.randomUUID().toString();
        return advertiserRepository.save(Advertiser.builder()
                .email(id + "@example.com")
                .companyName(id)
                .sector("tech")
                .website("https://example.com")
                .status(status)
                .build());
    }

    @Test
    void suspendingAdvertiser_publishesProfileSuspended(AssertablePublishedEvents events) {
        Advertiser advertiser = saveAdvertiser(ProfileStatue.ACTIVE);

        profileServices.update(advertiser.getId(), new ProfileReqDto(ProfileStatue.SUSPENDED));

        assertThat(events)
                .contains(ProfileSuspended.class)
                .matching(ProfileSuspended::profileId, advertiser.getId());
    }

    @Test
    void activatingAdvertiser_publishesNoProfileSuspended(AssertablePublishedEvents events) {
        Advertiser advertiser = saveAdvertiser(ProfileStatue.PENDING);

        profileServices.update(advertiser.getId(), new ProfileReqDto(ProfileStatue.ACTIVE));

        assertThat(events.eventOfTypeWasPublished(ProfileSuspended.class)).isFalse();
    }
}
