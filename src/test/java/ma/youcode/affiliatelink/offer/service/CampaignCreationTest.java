package ma.youcode.affiliatelink.offer.service;

import ma.youcode.affiliatelink.offer.dto.request.CampaignReqDto;
import ma.youcode.affiliatelink.offer.dto.response.CampaignResDto;
import ma.youcode.affiliatelink.offer.entity.Campaign;
import ma.youcode.affiliatelink.offer.entity.Offer;
import ma.youcode.affiliatelink.offer.enums.CampaignStatus;
import ma.youcode.affiliatelink.offer.enums.PayoutModel;
import ma.youcode.affiliatelink.offer.repository.CampaignRepository;
import ma.youcode.affiliatelink.offer.repository.OfferRepository;
import ma.youcode.affiliatelink.profile.AdvertiserApi;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CampaignCreationTest {

    @Mock
    private CampaignRepository campaignRepository;

    @Mock
    private OfferRepository offerRepository;

    @Mock
    private AdvertiserApi advertiserApi;

    @InjectMocks
    private CampaignServices campaignServices;

    @BeforeEach
    void activeAdvertiserOffer() {
        when(offerRepository.findById(5L)).thenReturn(Optional.of(Offer.builder().id(5L).advertiserId(9L).build()));
        when(advertiserApi.existsById(9L)).thenReturn(true);
        when(advertiserApi.isActive(9L)).thenReturn(true);
    }

    private CampaignReqDto request(PayoutModel model, String value, int durationDays) {
        LocalDate start = LocalDate.now();
        return new CampaignReqDto("Campaign", start, start.plusDays(durationDays),
                new BigDecimal("100"), model, new BigDecimal(value));
    }

    @ParameterizedTest(name = "{0} = {1}")
    @CsvSource({"CPC,0.01", "CPL,2", "CPA_FIXED,15", "CPA_PERCENT,0", "CPA_PERCENT,100"})
    void create_validPayout_savesDraftCampaign(PayoutModel model, String value) {
        when(campaignRepository.save(any(Campaign.class))).thenAnswer(call -> call.getArgument(0));

        CampaignResDto created = campaignServices.create(5L, request(model, value, 10));

        assertThat(created.status()).isEqualTo(CampaignStatus.DRAFT);
        assertThat(created.payoutValue()).isEqualByComparingTo(value);
        assertThat(created.offerId()).isEqualTo(5L);
    }

    @ParameterizedTest(name = "{0} = {1}, {2} days")
    @CsvSource({"CPC,0,10", "CPL,-1,10", "CPA_FIXED,0,10", "CPA_PERCENT,-1,10", "CPA_PERCENT,101,10",
            "CPC,5,0", "CPC,5,-3"})
    void create_invalidPayoutOrDates_throwsConflictAndSavesNothing(PayoutModel model, String value, int durationDays) {
        CampaignReqDto request = request(model, value, durationDays);

        assertThatThrownBy(() -> campaignServices.create(5L, request)).isInstanceOf(ConflictException.class);

        verify(campaignRepository, never()).save(any());
    }
}
