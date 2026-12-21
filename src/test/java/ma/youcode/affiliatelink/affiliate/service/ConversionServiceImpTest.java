package ma.youcode.affiliatelink.affiliate.service;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import ma.youcode.affiliatelink.affiliate.dto.request.PostbackReqDto;
import ma.youcode.affiliatelink.affiliate.dto.response.PostbackResult;
import ma.youcode.affiliatelink.affiliate.entity.Click;
import ma.youcode.affiliatelink.affiliate.entity.Conversion;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.affiliate.enums.ConversionType;
import ma.youcode.affiliatelink.affiliate.mapper.AffiliateMapper;
import ma.youcode.affiliatelink.affiliate.repository.ClickRepository;
import ma.youcode.affiliatelink.affiliate.repository.ConversionRepository;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.affiliate.service.impl.ConversionServiceImp;
import ma.youcode.affiliatelink.affiliate.service.inter.CommissionService;
import ma.youcode.affiliatelink.offer.CampaignInfo;
import ma.youcode.affiliatelink.offer.OfferApi;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import ma.youcode.affiliatelink.shared.metrics.AffiliateMetrics;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import ma.youcode.affiliatelink.affiliate.config.AffiliateProperties;
import java.time.Duration;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.KARIM;
import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.SALMA;
import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.campaign;
import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.click;
import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.participation;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConversionServiceImpTest {

    @Mock
    private ConversionRepository conversionRepository;
    @Mock
    private ClickRepository clickRepository;
    @Mock
    private ParticipationRepository participationRepository;
    @Mock
    private OfferApi offerApi;
    @Mock
    private CommissionService commissionService;
    @Spy
    private AffiliateMapper mapper = Mappers.getMapper(AffiliateMapper.class);

    @Spy
    private AffiliateProperties properties = AffiliateTestData.properties();
    @Spy
    AffiliateMetrics metrics = new AffiliateMetrics(new SimpleMeterRegistry());
    @InjectMocks
    private ConversionServiceImp service;

    private final Click recentClick = click(LocalDateTime.now().minusDays(1));
    private final Participation participation = participation(true);

    private PostbackReqDto sale(BigDecimal orderAmount) {
        return new PostbackReqDto(recentClick.getId(), "CMD-1", ConversionType.SALE, orderAmount);
    }

    // le clic, la participation et la campagne sont trouvés
    private void clickFound(CampaignInfo campaign) {
        when(conversionRepository.findByAdvertiserIdAndOrderId(SALMA, "CMD-1")).thenReturn(Optional.empty());
        when(clickRepository.findById(recentClick.getId())).thenReturn(Optional.of(recentClick));
        when(participationRepository.findById(7L)).thenReturn(Optional.of(participation));
        when(offerApi.getCampaign(3L)).thenReturn(campaign);
    }

    private void conversionSaved() {
        when(conversionRepository.save(any(Conversion.class))).thenAnswer(call -> {
            Conversion conversion = call.getArgument(0);
            conversion.setId(5L);
            return conversion;
        });
    }

    @Test
    void declare_newSale_createsConversionAndCommission() {
        CampaignInfo campaign = campaign("CPA_FIXED", "50", "ACTIVE");
        clickFound(campaign);
        conversionSaved();
        when(commissionService.create(campaign, participation, new BigDecimal("50"), 5L, null)).thenReturn(true);

        PostbackResult result = service.declare(SALMA, sale(null));

        assertThat(result.created()).isTrue();
        assertThat(result.conversion().orderId()).isEqualTo("CMD-1");
    }

    @Test
    void declare_percentageCampaign_commissionIsPercentOfOrder() {
        CampaignInfo campaign = campaign("CPA_PERCENT", "10", "ACTIVE");
        clickFound(campaign);
        conversionSaved();
        when(commissionService.create(eq(campaign), eq(participation), eq(new BigDecimal("20.00")), eq(5L), isNull()))
                .thenReturn(true);

        assertThat(service.declare(SALMA, sale(new BigDecimal("200"))).created()).isTrue();
    }

    @Test
    void declare_percentageCampaignWithoutAmount_throwsConflict() {
        clickFound(campaign("CPA_PERCENT", "10", "ACTIVE"));
        conversionSaved();

        assertThatThrownBy(() -> service.declare(SALMA, sale(null))).isInstanceOf(ConflictException.class);
    }

    @Test
    void declare_samePostbackTwice_returnsExistingWithoutCreating() {
        Conversion existing = new Conversion();
        existing.setId(5L);
        existing.setOrderId("CMD-1");
        when(conversionRepository.findByAdvertiserIdAndOrderId(SALMA, "CMD-1")).thenReturn(Optional.of(existing));

        PostbackResult result = service.declare(SALMA, sale(null));

        assertThat(result.created()).isFalse();
        verifyNoInteractions(commissionService);
        verify(conversionRepository, never()).save(any());
    }

    @Test
    void declare_unknownClick_throwsNotFound() {
        when(conversionRepository.findByAdvertiserIdAndOrderId(SALMA, "CMD-1")).thenReturn(Optional.empty());
        when(clickRepository.findById(recentClick.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.declare(SALMA, sale(null))).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void declare_campaignOfAnotherAdvertiser_isForbidden() {
        when(conversionRepository.findByAdvertiserIdAndOrderId(KARIM, "CMD-1")).thenReturn(Optional.empty());
        when(clickRepository.findById(recentClick.getId())).thenReturn(Optional.of(recentClick));
        when(participationRepository.findById(7L)).thenReturn(Optional.of(participation));
        when(offerApi.getCampaign(3L)).thenReturn(campaign("CPA_FIXED", "50", "ACTIVE"));

        assertThatThrownBy(() -> service.declare(KARIM, sale(null))).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void declare_clickOlderThan30Days_throwsConflict() {
        Click oldClick = click(LocalDateTime.now().minusDays(31));
        when(conversionRepository.findByAdvertiserIdAndOrderId(SALMA, "CMD-1")).thenReturn(Optional.empty());
        when(clickRepository.findById(oldClick.getId())).thenReturn(Optional.of(oldClick));
        when(participationRepository.findById(7L)).thenReturn(Optional.of(participation));
        when(offerApi.getCampaign(3L)).thenReturn(campaign("CPA_FIXED", "50", "ACTIVE"));

        PostbackReqDto request = new PostbackReqDto(oldClick.getId(), "CMD-1", ConversionType.SALE, null);
        assertThatThrownBy(() -> service.declare(SALMA, request)).isInstanceOf(ConflictException.class);
    }

    @Test
    void declare_leadOnSaleCampaign_throwsConflict() {
        clickFound(campaign("CPA_FIXED", "50", "ACTIVE"));

        PostbackReqDto lead = new PostbackReqDto(recentClick.getId(), "CMD-1", ConversionType.LEAD, null);
        assertThatThrownBy(() -> service.declare(SALMA, lead)).isInstanceOf(ConflictException.class);
    }

    @Test
    void declare_leadOnCplCampaign_isAccepted() {
        CampaignInfo campaign = campaign("CPL", "5", "ACTIVE");
        clickFound(campaign);
        conversionSaved();
        when(commissionService.create(campaign, participation, new BigDecimal("5"), 5L, null)).thenReturn(true);

        PostbackReqDto lead = new PostbackReqDto(recentClick.getId(), "CMD-1", ConversionType.LEAD, null);
        assertThat(service.declare(SALMA, lead).created()).isTrue();
    }

    @Test
    void declare_budgetExhausted_throwsConflict() {
        CampaignInfo campaign = campaign("CPA_FIXED", "50", "ACTIVE");
        clickFound(campaign);
        conversionSaved();
        when(commissionService.create(campaign, participation, new BigDecimal("50"), 5L, null)).thenReturn(false);

        assertThatThrownBy(() -> service.declare(SALMA, sale(null))).isInstanceOf(ConflictException.class);
    }

    @Test
    void declare_shorterAttributionWindowInConfig_refusesOlderClick() {
        // la fenêtre vient de la configuration : à 7 jours, un clic de 8 jours est refusé
        when(properties.attributionWindow()).thenReturn(Duration.ofDays(7));
        Click click = click(LocalDateTime.now().minusDays(8));
        when(conversionRepository.findByAdvertiserIdAndOrderId(SALMA, "CMD-1")).thenReturn(Optional.empty());
        when(clickRepository.findById(click.getId())).thenReturn(Optional.of(click));
        when(participationRepository.findById(7L)).thenReturn(Optional.of(participation));
        when(offerApi.getCampaign(3L)).thenReturn(campaign("CPA_FIXED", "50", "ACTIVE"));

        PostbackReqDto request = new PostbackReqDto(click.getId(), "CMD-1", ConversionType.SALE, null);
        assertThatThrownBy(() -> service.declare(SALMA, request)).isInstanceOf(ConflictException.class);
    }
}
