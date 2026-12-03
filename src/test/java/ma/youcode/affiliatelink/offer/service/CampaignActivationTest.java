package ma.youcode.affiliatelink.offer.service;

import ma.youcode.affiliatelink.offer.entity.Campaign;
import ma.youcode.affiliatelink.offer.entity.Offer;
import ma.youcode.affiliatelink.offer.enums.CampaignStatus;
import ma.youcode.affiliatelink.offer.repository.CampaignRepository;
import ma.youcode.affiliatelink.offer.repository.OfferRepository;
import ma.youcode.affiliatelink.profile.AdvertiserApi;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CampaignActivationTest {

    @Mock
    private CampaignRepository campaignRepository;

    @Mock
    private OfferRepository offerRepository;

    @Mock
    private AdvertiserApi advertiserApi;

    @InjectMocks
    private CampaignServices campaignServices;

    private final Offer offer = Offer.builder().id(8L).build();

    private Campaign campaign(LocalDate endDate) {
        Campaign campaign = Campaign.builder()
                .name("Campaign")
                .startDate(LocalDate.now().minusDays(5))
                .endDate(endDate)
                .build();
        campaign.setOffer(offer);
        return campaign;
    }

    @Test
    void changeStatus_activatingCampaign_pausesActiveCampaignOfSameOffer() {
        Campaign alreadyActive = campaign(LocalDate.now().plusDays(10));
        alreadyActive.transitionTo(CampaignStatus.ACTIVE);
        Campaign draft = campaign(LocalDate.now().plusDays(10));
        when(campaignRepository.findLockedById(2L)).thenReturn(Optional.of(draft));
        when(campaignRepository.findByOfferIdAndStatus(8L, CampaignStatus.ACTIVE)).thenReturn(List.of(alreadyActive));

        campaignServices.changeStatus(2L, CampaignStatus.ACTIVE);

        assertThat(draft.getStatus()).isEqualTo(CampaignStatus.ACTIVE);
        assertThat(alreadyActive.getStatus()).isEqualTo(CampaignStatus.PAUSED);
    }

    @Test
    void changeStatus_activatingExpiredCampaign_throwsConflict() {
        Campaign expired = campaign(LocalDate.now().minusDays(1));
        when(campaignRepository.findLockedById(3L)).thenReturn(Optional.of(expired));
        when(campaignRepository.findByOfferIdAndStatus(8L, CampaignStatus.ACTIVE)).thenReturn(List.of());

        assertThatThrownBy(() -> campaignServices.changeStatus(3L, CampaignStatus.ACTIVE))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Expired campaign cannot be activated");

        assertThat(expired.getStatus()).isEqualTo(CampaignStatus.DRAFT);
    }
}
