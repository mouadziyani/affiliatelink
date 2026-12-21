package ma.youcode.affiliatelink.affiliate.service;

import ma.youcode.affiliatelink.affiliate.entity.Click;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.affiliate.repository.ClickRepository;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.affiliate.service.impl.TrackingServiceImp;
import ma.youcode.affiliatelink.affiliate.service.inter.CommissionService;
import ma.youcode.affiliatelink.offer.CampaignInfo;
import ma.youcode.affiliatelink.offer.OfferApi;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import ma.youcode.affiliatelink.shared.metrics.AffiliateMetrics;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ma.youcode.affiliatelink.affiliate.config.AffiliateProperties;
import org.mockito.Spy;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.campaign;
import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.participation;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrackingServiceImpTest {

    @Mock
    private ParticipationRepository participationRepository;
    @Mock
    private ClickRepository clickRepository;
    @Mock
    private OfferApi offerApi;
    @Mock
    private IpHasher ipHasher;
    @Mock
    private CommissionService commissionService;
    @Spy
    private AffiliateProperties properties = AffiliateTestData.properties();
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    @Spy
    private AffiliateMetrics metrics = new AffiliateMetrics(registry);

    @InjectMocks
    private TrackingServiceImp service;

    private final Participation participation = participation(true);

    // le lien existe, l'IP est hashée, le clic est sauvegardé avec un UUID
    private void linkFound(CampaignInfo campaign, boolean alreadyBilled) {
        when(participationRepository.findByCode("code-123")).thenReturn(Optional.of(participation));
        when(offerApi.getCampaign(3L)).thenReturn(campaign);
        when(ipHasher.hash("1.2.3.4")).thenReturn("hash");
        when(clickRepository.existsByParticipationIdAndIpHashAndBillableTrueAndCreatedAtAfter(
                eq(7L), eq("hash"), any(LocalDateTime.class))).thenReturn(alreadyBilled);
        when(clickRepository.save(any(Click.class))).thenAnswer(call -> {
            Click click = call.getArgument(0);
            click.setId(UUID.fromString("11111111-1111-1111-1111-111111111111"));
            return click;
        });
    }

    @Test
    void click_firstCpcClick_isBillableAndPaysCommission() {
        CampaignInfo campaign = campaign("CPC", "2", "ACTIVE");
        linkFound(campaign, false);

        String url = service.click("code-123", "1.2.3.4");

        assertThat(url).isEqualTo("https://shop.ma/serum?aff_click_id=11111111-1111-1111-1111-111111111111");
        verify(commissionService).create(eq(campaign), eq(participation), eq(new BigDecimal("2")), isNull(), any(UUID.class));
    }

    @Test
    void click_sameIpWithin10Minutes_isNotBillable() {
        linkFound(campaign("CPC", "2", "ACTIVE"), true);

        service.click("code-123", "1.2.3.4");

        verifyNoInteractions(commissionService);
    }

    @Test
    void click_landingUrlWithQuery_addsParameterWithAmpersand() {
        CampaignInfo campaign = new CampaignInfo(3L, 10L, "https://shop.ma/p?ref=1", "ACTIVE", "CPA_FIXED",
                new BigDecimal("50"), new BigDecimal("1000"));
        linkFound(campaign, false);

        assertThat(service.click("code-123", "1.2.3.4")).contains("?ref=1&aff_click_id=");
        verifyNoInteractions(commissionService);
    }

    @Test
    void click_unknownCode_throwsNotFound() {
        when(participationRepository.findByCode("nope")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.click("nope", "1.2.3.4")).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void click_disabledParticipation_throwsNotFound() {
        when(participationRepository.findByCode("code-123")).thenReturn(Optional.of(participation(false)));

        assertThatThrownBy(() -> service.click("code-123", "1.2.3.4")).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void click_pausedCampaign_throwsNotFound() {
        when(participationRepository.findByCode("code-123")).thenReturn(Optional.of(participation));
        when(offerApi.getCampaign(3L)).thenReturn(campaign("CPC", "2", "PAUSED"));

        assertThatThrownBy(() -> service.click("code-123", "1.2.3.4")).isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------- métrique affiliate.clics ----------

    @Test
    void click_firstClick_isCountedAsBillable() {
        linkFound(campaign("CPC", "2", "ACTIVE"), false);

        service.click("code-123", "1.2.3.4");

        assertThat(registry.counter("affiliate.clics", "facturable", "true").count()).isEqualTo(1);
        assertThat(registry.counter("affiliate.clics", "facturable", "false").count()).isZero();
    }

    @Test
    void click_sameIpWithin10Minutes_isCountedAsNotBillable() {
        linkFound(campaign("CPC", "2", "ACTIVE"), true);

        service.click("code-123", "1.2.3.4");

        assertThat(registry.counter("affiliate.clics", "facturable", "false").count()).isEqualTo(1);
        assertThat(registry.counter("affiliate.clics", "facturable", "true").count()).isZero();
    }
}