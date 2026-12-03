package ma.youcode.affiliatelink.offer;

import ma.youcode.affiliatelink.offer.entity.Campaign;
import ma.youcode.affiliatelink.offer.entity.Offer;
import ma.youcode.affiliatelink.offer.enums.CampaignStatus;
import ma.youcode.affiliatelink.offer.enums.OfferNiche;
import ma.youcode.affiliatelink.offer.enums.PayoutModel;
import ma.youcode.affiliatelink.offer.repository.CampaignRepository;
import ma.youcode.affiliatelink.offer.repository.OfferRepository;
import ma.youcode.affiliatelink.profile.AdvertiserApi;
import ma.youcode.affiliatelink.profile.ProfileSuspended;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.modulith.test.Scenario;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@ApplicationModuleTest
class OfferModuleIT {

    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @MockitoBean
    private AdvertiserApi advertiserApi;

    @Autowired
    private OfferRepository offerRepository;

    @Autowired
    private CampaignRepository campaignRepository;

    private long saveActiveCampaign(long advertiserId) {
        Offer offer = Offer.builder()
                .advertiserId(advertiserId)
                .title("Offer")
                .description("Description")
                .landingUrl("https://example.com")
                .offerNiche(OfferNiche.TECH)
                .build();
        Campaign campaign = Campaign.builder()
                .name("Campaign")
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(10))
                .budget(new BigDecimal("100"))
                .payoutModel(PayoutModel.CPC)
                .payoutValue(BigDecimal.ONE)
                .build();
        campaign.transitionTo(CampaignStatus.ACTIVE);
        offer.addCampaign(campaign);
        offerRepository.save(offer);
        return campaign.getId();
    }

    private CampaignStatus statusOf(long campaignId) {
        return campaignRepository.findById(campaignId).orElseThrow().getStatus();
    }

    @Test
    void profileSuspended_pausesActiveCampaignsOfThatAdvertiser(Scenario scenario) {
        long campaignId = saveActiveCampaign(1L);

        scenario.publish(new ProfileSuspended(1L))
                .andWaitForStateChange(() -> statusOf(campaignId), status -> status == CampaignStatus.PAUSED)
                .andVerify(status -> assertThat(status).isEqualTo(CampaignStatus.PAUSED));
    }

    @Test
    void profileSuspended_leavesCampaignsOfOtherAdvertisersActive(Scenario scenario) {
        long suspendedCampaign = saveActiveCampaign(2L);
        long otherCampaign = saveActiveCampaign(3L);

        scenario.publish(new ProfileSuspended(2L))
                .andWaitForStateChange(() -> statusOf(suspendedCampaign), status -> status == CampaignStatus.PAUSED)
                .andVerify(status -> assertThat(statusOf(otherCampaign)).isEqualTo(CampaignStatus.ACTIVE));
    }
}
