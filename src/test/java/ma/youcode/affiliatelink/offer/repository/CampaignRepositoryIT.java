package ma.youcode.affiliatelink.offer.repository;

import ma.youcode.affiliatelink.offer.entity.Campaign;
import ma.youcode.affiliatelink.offer.entity.Offer;
import ma.youcode.affiliatelink.offer.enums.CampaignStatus;
import ma.youcode.affiliatelink.offer.enums.OfferNiche;
import ma.youcode.affiliatelink.offer.enums.PayoutModel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CampaignRepositoryIT {

    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private OfferRepository offerRepository;

    @Autowired
    private CampaignRepository campaignRepository;

    private Campaign saveCampaign(long advertiserId, boolean active) {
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
        if (active) {
            campaign.transitionTo(CampaignStatus.ACTIVE);
        }
        offer.addCampaign(campaign);
        offerRepository.saveAndFlush(offer);
        return campaign;
    }

    @Test
    void findByOfferAdvertiserIdAndStatus_activeCampaign_isFound() {
        Campaign active = saveCampaign(1L, true);

        var found = campaignRepository.findByOfferAdvertiserIdAndStatus(1L, CampaignStatus.ACTIVE);

        assertThat(found).extracting(Campaign::getId).containsExactly(active.getId());
    }

    @Test
    void findByOfferAdvertiserIdAndStatus_draftCampaign_isIgnored() {
        saveCampaign(2L, false);

        var found = campaignRepository.findByOfferAdvertiserIdAndStatus(2L, CampaignStatus.ACTIVE);

        assertThat(found).isEmpty();
    }
}
