package ma.youcode.affiliatelink.offer.service;

import ma.youcode.affiliatelink.offer.CampaignStatusChanged;
import ma.youcode.affiliatelink.offer.dto.response.CampaignResDto;
import ma.youcode.affiliatelink.offer.entity.Campaign;
import ma.youcode.affiliatelink.offer.entity.Offer;
import ma.youcode.affiliatelink.offer.enums.CampaignStatus;
import ma.youcode.affiliatelink.offer.enums.PayoutModel;
import ma.youcode.affiliatelink.offer.mapper.OfferMapper;
import ma.youcode.affiliatelink.offer.repository.CampaignRepository;
import ma.youcode.affiliatelink.offer.repository.OfferRepository;
import ma.youcode.affiliatelink.offer.service.impl.CampaignServicesImp;
import ma.youcode.affiliatelink.profile.AdvertiserApi;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import ma.youcode.affiliatelink.shared.metrics.AffiliateMetrics;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static ma.youcode.affiliatelink.offer.service.OfferTestData.KARIM;
import static ma.youcode.affiliatelink.offer.service.OfferTestData.SALMA;
import static ma.youcode.affiliatelink.offer.service.OfferTestData.campaign;
import static ma.youcode.affiliatelink.offer.service.OfferTestData.campaignRequest;
import static ma.youcode.affiliatelink.offer.service.OfferTestData.offer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CampaignServicesImpTest {

    @Mock
    private CampaignRepository campaignRepository;
    @Mock
    private OfferRepository offerRepository;
    @Mock
    private AdvertiserApi advertiserApi;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Spy
    private OfferMapper mapper = Mappers.getMapper(OfferMapper.class);
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    @Spy
    private AffiliateMetrics metrics = new AffiliateMetrics(registry);

    @InjectMocks
    private CampaignServicesImp service;

    private void salmaIsActive() {
        when(advertiserApi.existsById(SALMA)).thenReturn(true);
        when(advertiserApi.isActive(SALMA)).thenReturn(true);
    }

    @Test
    void create_validCampaign_isSavedAsDraft() {
        when(offerRepository.findById(1L)).thenReturn(Optional.of(offer(1L, SALMA)));
        salmaIsActive();
        when(campaignRepository.save(any(Campaign.class))).thenAnswer(call -> call.getArgument(0));

        CampaignResDto result = service.create(1L, SALMA, campaignRequest(PayoutModel.CPA_PERCENT, "10"));

        assertThat(result.offerId()).isEqualTo(1L);
        assertThat(result.status()).isEqualTo(CampaignStatus.DRAFT);
    }

    @Test
    void create_offerOfAnotherAdvertiser_isForbidden() {
        when(offerRepository.findById(1L)).thenReturn(Optional.of(offer(1L, SALMA)));

        assertThatThrownBy(() -> service.create(1L, KARIM, campaignRequest(PayoutModel.CPC, "2")))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void create_unknownOffer_throwsNotFound() {
        when(offerRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(9L, SALMA, campaignRequest(PayoutModel.CPC, "2")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void create_percentageAbove100_throwsConflict() {
        when(offerRepository.findById(1L)).thenReturn(Optional.of(offer(1L, SALMA)));
        salmaIsActive();

        assertThatThrownBy(() -> service.create(1L, SALMA, campaignRequest(PayoutModel.CPA_PERCENT, "150")))
                .isInstanceOf(ConflictException.class);
        verify(campaignRepository, never()).save(any());
    }

    @Test
    void create_zeroPayout_throwsConflict() {
        when(offerRepository.findById(1L)).thenReturn(Optional.of(offer(1L, SALMA)));
        salmaIsActive();

        assertThatThrownBy(() -> service.create(1L, SALMA, campaignRequest(PayoutModel.CPL, "0")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void create_inactiveAdvertiser_throwsConflict() {
        when(offerRepository.findById(1L)).thenReturn(Optional.of(offer(1L, SALMA)));
        when(advertiserApi.existsById(SALMA)).thenReturn(true);
        when(advertiserApi.isActive(SALMA)).thenReturn(false);

        assertThatThrownBy(() -> service.create(1L, SALMA, campaignRequest(PayoutModel.CPC, "2")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void changeStatus_activate_pausesTheOtherActiveCampaign() {
        Offer offer = offer(1L, SALMA);
        Campaign current = campaign(offer);
        current.transitionTo(CampaignStatus.ACTIVE);
        Campaign next = campaign(offer);
        when(campaignRepository.findLockedById(2L)).thenReturn(Optional.of(next));
        when(campaignRepository.findByOfferIdAndStatus(1L, CampaignStatus.ACTIVE)).thenReturn(List.of(current));

        service.changeStatus(2L, SALMA, CampaignStatus.ACTIVE);

        assertThat(next.getStatus()).isEqualTo(CampaignStatus.ACTIVE);
        assertThat(current.getStatus()).isEqualTo(CampaignStatus.PAUSED);
        // une notification pour la campagne mise en pause, une pour la campagne activée
        verify(eventPublisher, times(2)).publishEvent(any(CampaignStatusChanged.class));
    }

    @Test
    void changeStatus_campaignOfAnotherAdvertiser_isForbidden() {
        when(campaignRepository.findLockedById(2L)).thenReturn(Optional.of(campaign(offer(1L, SALMA))));

        assertThatThrownBy(() -> service.changeStatus(2L, KARIM, CampaignStatus.ACTIVE))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void changeStatus_forbiddenTransition_throwsConflict() {
        Campaign draft = campaign(offer(1L, SALMA));
        when(campaignRepository.findLockedById(2L)).thenReturn(Optional.of(draft));

        assertThatThrownBy(() -> service.changeStatus(2L, SALMA, CampaignStatus.PAUSED))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void changeStatus_unknownCampaign_throwsNotFound() {
        when(campaignRepository.findLockedById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changeStatus(9L, SALMA, CampaignStatus.ACTIVE))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getByStatus_getActive_getByOffer_returnCampaigns() {
        Campaign campaign = campaign(offer(1L, SALMA));
        when(campaignRepository.findByStatus(CampaignStatus.ACTIVE)).thenReturn(List.of(campaign));
        when(campaignRepository.findByOfferIdAndStatus(1L, CampaignStatus.ACTIVE)).thenReturn(List.of(campaign));

        assertThat(service.getByStatus(CampaignStatus.ACTIVE)).hasSize(1);
        assertThat(service.getActive()).hasSize(1);
        assertThat(service.getByOffer(1L)).hasSize(1);
    }

    @Test
    void pauseActiveForAdvertiser_pausesActiveCampaigns() {
        Campaign active = campaign(offer(1L, SALMA));
        active.transitionTo(CampaignStatus.ACTIVE);
        when(campaignRepository.findByOfferAdvertiserIdAndStatus(SALMA, CampaignStatus.ACTIVE)).thenReturn(List.of(active));

        service.pauseActiveForAdvertiser(SALMA);

        assertThat(active.getStatus()).isEqualTo(CampaignStatus.PAUSED);
        verify(eventPublisher).publishEvent(any(CampaignStatusChanged.class));
    }

    @Test
    void pauseForExhaustedBudget_activeCampaign_isPausedAndEventPublished() {
        Campaign active = campaign(offer(1L, SALMA));
        active.transitionTo(CampaignStatus.ACTIVE);
        when(campaignRepository.findLockedById(5L)).thenReturn(Optional.of(active));

        service.pauseForExhaustedBudget(5L);

        assertThat(active.getStatus()).isEqualTo(CampaignStatus.PAUSED);
        verify(eventPublisher).publishEvent(any(CampaignStatusChanged.class));
    }

    @Test
    void pauseForExhaustedBudget_campaignNotActive_publishesNothing() {
        Campaign draft = campaign(offer(1L, SALMA));
        when(campaignRepository.findLockedById(5L)).thenReturn(Optional.of(draft));

        service.pauseForExhaustedBudget(5L);

        assertThat(draft.getStatus()).isEqualTo(CampaignStatus.DRAFT);
        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }

    // ---------- métrique affiliate.campagnes.pauses ----------

    @Test
    void pauseActiveForAdvertiser_isCountedAsAdvertiserSuspended() {
        Campaign first = campaign(offer(1L, SALMA));
        first.transitionTo(CampaignStatus.ACTIVE);
        Campaign second = campaign(offer(2L, SALMA));
        second.transitionTo(CampaignStatus.ACTIVE);
        when(campaignRepository.findByOfferAdvertiserIdAndStatus(SALMA, CampaignStatus.ACTIVE))
                .thenReturn(List.of(first, second));

        service.pauseActiveForAdvertiser(SALMA);

        assertThat(registry.counter("affiliate.campagnes.pauses", "cause", "advertiser_suspendu").count())
                .isEqualTo(2);
    }

    @Test
    void pauseForExhaustedBudget_isCountedAsBudgetEpuise() {
        Campaign active = campaign(offer(1L, SALMA));
        active.transitionTo(CampaignStatus.ACTIVE);
        when(campaignRepository.findLockedById(5L)).thenReturn(Optional.of(active));

        service.pauseForExhaustedBudget(5L);

        assertThat(registry.counter("affiliate.campagnes.pauses", "cause", "budget_epuise").count()).isEqualTo(1);
    }

    @Test
    void pauseForExhaustedBudget_campaignNotActive_isNotCounted() {
        Campaign draft = campaign(offer(1L, SALMA));
        when(campaignRepository.findLockedById(5L)).thenReturn(Optional.of(draft));

        service.pauseForExhaustedBudget(5L);

        assertThat(registry.counter("affiliate.campagnes.pauses", "cause", "budget_epuise").count()).isZero();
    }
}