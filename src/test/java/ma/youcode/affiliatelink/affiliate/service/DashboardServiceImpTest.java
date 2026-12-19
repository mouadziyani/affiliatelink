package ma.youcode.affiliatelink.affiliate.service;

import ma.youcode.affiliatelink.affiliate.dto.response.CampaignStatsDto;
import ma.youcode.affiliatelink.affiliate.dto.response.ParticipationStatsDto;
import ma.youcode.affiliatelink.affiliate.enums.CommissionStatus;
import ma.youcode.affiliatelink.affiliate.mapper.AffiliateMapper;
import ma.youcode.affiliatelink.affiliate.repository.CampaignBudgetRepository;
import ma.youcode.affiliatelink.affiliate.repository.ClickRepository;
import ma.youcode.affiliatelink.affiliate.repository.CommissionRepository;
import ma.youcode.affiliatelink.affiliate.repository.ConversionRepository;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.affiliate.service.impl.DashboardServiceImp;
import ma.youcode.affiliatelink.offer.OfferApi;
import ma.youcode.affiliatelink.security.CurrentUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.KARIM;
import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.SALMA;
import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.YOUSSEF;
import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.budget;
import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.campaign;
import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.commission;
import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.participation;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceImpTest {

    @Mock
    private ParticipationRepository participationRepository;
    @Mock
    private ClickRepository clickRepository;
    @Mock
    private ConversionRepository conversionRepository;
    @Mock
    private CommissionRepository commissionRepository;
    @Mock
    private CampaignBudgetRepository budgetRepository;
    @Mock
    private OfferApi offerApi;
    @Spy
    private AffiliateMapper mapper = Mappers.getMapper(AffiliateMapper.class);

    @InjectMocks
    private DashboardServiceImp service;

    private final PageRequest page = PageRequest.of(0, 10);

    @Test
    void publisherStats_countsClicksAndSumsCommissions() {
        when(participationRepository.findByPublisherId(YOUSSEF, page))
                .thenReturn(new PageImpl<>(List.of(participation(true))));
        when(clickRepository.countByParticipationIdAndBillable(7L, true)).thenReturn(4L);
        when(clickRepository.countByParticipationIdAndBillable(7L, false)).thenReturn(1L);
        when(conversionRepository.countByParticipationId(7L)).thenReturn(2L);
        when(commissionRepository.sumByParticipation(7L, CommissionStatus.EN_ATTENTE)).thenReturn(new BigDecimal("50"));
        when(commissionRepository.sumByParticipation(7L, CommissionStatus.VALIDEE)).thenReturn(null);
        when(commissionRepository.sumByParticipation(7L, CommissionStatus.REFUSEE)).thenReturn(null);

        ParticipationStatsDto stats = service.publisherStats(YOUSSEF, page).getContent().get(0);

        assertThat(stats.billableClicks()).isEqualTo(4);
        assertThat(stats.pending()).isEqualByComparingTo("50");
        assertThat(stats.validated()).isEqualByComparingTo("0");
    }

    @Test
    void campaignStats_ownCampaign_returnsStatsWithBudget() {
        when(offerApi.getCampaign(3L)).thenReturn(campaign("CPC", "2", "ACTIVE"));
        when(budgetRepository.findById(3L)).thenReturn(Optional.of(budget("1000", "120")));

        CampaignStatsDto stats = service.campaignStats(SALMA, 3L);

        assertThat(stats.engagedBudget()).isEqualByComparingTo("120");
        assertThat(stats.totalBudget()).isEqualByComparingTo("1000");
    }

    @Test
    void campaignStats_campaignOfAnotherAdvertiser_isForbidden() {
        when(offerApi.getCampaign(3L)).thenReturn(campaign("CPC", "2", "ACTIVE"));

        assertThatThrownBy(() -> service.campaignStats(KARIM, 3L)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void advertiserStats_campaignWithoutBudget_engagedIsZero() {
        when(offerApi.getCampaignsOfAdvertiser(SALMA, page))
                .thenReturn(new PageImpl<>(List.of(campaign("CPC", "2", "ACTIVE"))));
        when(budgetRepository.findById(3L)).thenReturn(Optional.empty());

        assertThat(service.advertiserStats(SALMA, page).getContent().get(0).engagedBudget()).isEqualByComparingTo("0");
    }

    @Test
    void commissions_publisher_seesHisCommissions() {
        when(commissionRepository.findByPublisherId(YOUSSEF, page)).thenReturn(new PageImpl<>(List.of(commission())));

        assertThat(service.commissions(new CurrentUser(3L, YOUSSEF, "PUBLISHER"), page).getContent()).hasSize(1);
    }

    @Test
    void commissions_advertiser_seesCommissionsOfHisCampaigns() {
        when(commissionRepository.findByAdvertiserId(SALMA, page)).thenReturn(new PageImpl<>(List.of(commission())));

        assertThat(service.commissions(new CurrentUser(1L, SALMA, "ADVERTISER"), page).getContent()).hasSize(1);
    }

    @Test
    void commissions_admin_isForbidden() {
        assertThatThrownBy(() -> service.commissions(new CurrentUser(9L, null, "ADMIN"), page))
                .isInstanceOf(AccessDeniedException.class);
    }
}
