package ma.youcode.affiliatelink.affiliate.service;

import ma.youcode.affiliatelink.affiliate.dto.response.ParticipationResDto;
import ma.youcode.affiliatelink.affiliate.entity.CampaignBudget;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.affiliate.mapper.AffiliateMapper;
import ma.youcode.affiliatelink.affiliate.repository.CampaignBudgetRepository;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.affiliate.service.impl.ParticipationServiceImp;
import ma.youcode.affiliatelink.offer.OfferApi;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.YOUSSEF;
import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.campaign;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ParticipationServiceImpTest {

    @Mock
    private ParticipationRepository participationRepository;
    @Mock
    private CampaignBudgetRepository budgetRepository;
    @Mock
    private ProfileApi profileApi;
    @Mock
    private OfferApi offerApi;

    private ParticipationServiceImp service;

    // les règles métier viennent de AffiliateProperties : on crée le service à la main
    @BeforeEach
    void setUp() {
        service = new ParticipationServiceImp(participationRepository, budgetRepository, profileApi, offerApi,
                Mappers.getMapper(AffiliateMapper.class), AffiliateTestData.properties());
    }

    @Test
    void join_firstPublisher_createsLinkAndBudget() {
        when(profileApi.isActive(YOUSSEF)).thenReturn(true);
        when(offerApi.getCampaign(3L)).thenReturn(campaign("CPC", "2", "ACTIVE"));
        when(participationRepository.existsByPublisherIdAndCampaignId(YOUSSEF, 3L)).thenReturn(false);
        when(participationRepository.save(any(Participation.class))).thenAnswer(call -> call.getArgument(0));
        when(budgetRepository.existsById(3L)).thenReturn(false);

        ParticipationResDto result = service.join(YOUSSEF, 3L);

        assertThat(result.publisherId()).isEqualTo(YOUSSEF);
        assertThat(result.affiliateLink()).startsWith("http://localhost:8080/r/");
        verify(budgetRepository).save(any(CampaignBudget.class));
    }

    @Test
    void join_budgetAlreadyExists_doesNotCreateItAgain() {
        when(profileApi.isActive(YOUSSEF)).thenReturn(true);
        when(offerApi.getCampaign(3L)).thenReturn(campaign("CPC", "2", "ACTIVE"));
        when(participationRepository.existsByPublisherIdAndCampaignId(YOUSSEF, 3L)).thenReturn(false);
        when(participationRepository.save(any(Participation.class))).thenAnswer(call -> call.getArgument(0));
        when(budgetRepository.existsById(3L)).thenReturn(true);

        service.join(YOUSSEF, 3L);

        verify(budgetRepository, never()).save(any());
    }

    @Test
    void join_inactivePublisher_throwsConflict() {
        when(profileApi.isActive(YOUSSEF)).thenReturn(false);

        assertThatThrownBy(() -> service.join(YOUSSEF, 3L)).isInstanceOf(ConflictException.class);
        verify(participationRepository, never()).save(any());
    }

    @Test
    void join_pausedCampaign_throwsConflict() {
        when(profileApi.isActive(YOUSSEF)).thenReturn(true);
        when(offerApi.getCampaign(3L)).thenReturn(campaign("CPC", "2", "PAUSED"));

        assertThatThrownBy(() -> service.join(YOUSSEF, 3L)).isInstanceOf(ConflictException.class);
    }

    @Test
    void join_twice_throwsConflict() {
        when(profileApi.isActive(YOUSSEF)).thenReturn(true);
        when(offerApi.getCampaign(3L)).thenReturn(campaign("CPC", "2", "ACTIVE"));
        when(participationRepository.existsByPublisherIdAndCampaignId(YOUSSEF, 3L)).thenReturn(true);

        assertThatThrownBy(() -> service.join(YOUSSEF, 3L)).isInstanceOf(ConflictException.class);
    }
}
