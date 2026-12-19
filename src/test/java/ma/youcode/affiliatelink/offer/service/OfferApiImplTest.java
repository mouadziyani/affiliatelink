package ma.youcode.affiliatelink.offer.service;

import ma.youcode.affiliatelink.offer.CampaignInfo;
import ma.youcode.affiliatelink.offer.entity.Campaign;
import ma.youcode.affiliatelink.offer.repository.CampaignRepository;
import ma.youcode.affiliatelink.offer.service.impl.OfferApiImpl;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static ma.youcode.affiliatelink.offer.service.OfferTestData.SALMA;
import static ma.youcode.affiliatelink.offer.service.OfferTestData.campaign;
import static ma.youcode.affiliatelink.offer.service.OfferTestData.offer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OfferApiImplTest {

    @Mock
    private CampaignRepository campaignRepository;

    @InjectMocks
    private OfferApiImpl offerApi;

    @Test
    void getCampaign_existing_returnsInfoForOtherModules() {
        Campaign campaign = campaign(offer(1L, SALMA));
        when(campaignRepository.findById(5L)).thenReturn(Optional.of(campaign));

        CampaignInfo info = offerApi.getCampaign(5L);

        assertThat(info.advertiserId()).isEqualTo(SALMA);
        assertThat(info.landingUrl()).isEqualTo("https://shop.ma");
        assertThat(info.payoutModel()).isEqualTo("CPC");
        assertThat(info.isActive()).isFalse();
    }

    @Test
    void getCampaign_unknown_throwsNotFound() {
        when(campaignRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> offerApi.getCampaign(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getCampaignsOfAdvertiser_returnsPage() {
        PageRequest page = PageRequest.of(0, 10);
        when(campaignRepository.findByOfferAdvertiserId(SALMA, page))
                .thenReturn(new PageImpl<>(List.of(campaign(offer(1L, SALMA)))));

        assertThat(offerApi.getCampaignsOfAdvertiser(SALMA, page).getContent()).hasSize(1);
    }
}
