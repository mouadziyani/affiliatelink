package ma.youcode.affiliatelink.affiliate.service;

import ma.youcode.affiliatelink.affiliate.dto.request.DecisionReqDto;
import ma.youcode.affiliatelink.affiliate.entity.Commission;
import ma.youcode.affiliatelink.affiliate.enums.CommissionStatus;
import ma.youcode.affiliatelink.affiliate.mapper.AffiliateMapper;
import ma.youcode.affiliatelink.affiliate.repository.CommissionRepository;
import ma.youcode.affiliatelink.affiliate.service.impl.CommissionServiceImp;
import ma.youcode.affiliatelink.affiliate.service.inter.BudgetService;
import ma.youcode.affiliatelink.offer.CampaignInfo;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import ma.youcode.affiliatelink.shared.metrics.AffiliateMetrics;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.Optional;

import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.KARIM;
import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.SALMA;
import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.YOUSSEF;
import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.campaign;
import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.commission;
import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.participation;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommissionServiceImpTest {

    @Mock
    private CommissionRepository commissionRepository;
    @Mock
    private BudgetService budgetService;
    @Spy
    private AffiliateMapper mapper = Mappers.getMapper(AffiliateMapper.class);
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    @Spy
    private AffiliateMetrics metrics = new AffiliateMetrics(registry);

    @InjectMocks
    private CommissionServiceImp service;

    @Test
    void create_budgetReserved_savesPendingCommission() {
        CampaignInfo campaign = campaign("CPA_FIXED", "50", "ACTIVE");
        when(budgetService.reserve(campaign, new BigDecimal("50"))).thenReturn(true);

        assertThat(service.create(campaign, participation(true), new BigDecimal("50"), 5L, null)).isTrue();

        ArgumentCaptor<Commission> saved = ArgumentCaptor.forClass(Commission.class);
        verify(commissionRepository).save(saved.capture());
        assertThat(saved.getValue().getStatus()).isEqualTo(CommissionStatus.EN_ATTENTE);
        assertThat(saved.getValue().getPublisherId()).isEqualTo(YOUSSEF);
        assertThat(saved.getValue().getAdvertiserId()).isEqualTo(SALMA);
    }

    @Test
    void create_budgetExhausted_savesNothing() {
        CampaignInfo campaign = campaign("CPA_FIXED", "50", "ACTIVE");
        when(budgetService.reserve(campaign, new BigDecimal("50"))).thenReturn(false);

        assertThat(service.create(campaign, participation(true), new BigDecimal("50"), 5L, null)).isFalse();
        verify(commissionRepository, never()).save(any());
    }

    @Test
    void decide_ownerValidates_becomesValidee() {
        Commission commission = commission();
        when(commissionRepository.findById(1L)).thenReturn(Optional.of(commission));

        assertThat(service.decide(SALMA, 1L, new DecisionReqDto(true, null)).status())
                .isEqualTo(CommissionStatus.VALIDEE);
        verifyNoInteractions(budgetService);
    }

    @Test
    void decide_ownerRefusesWithReason_becomesRefuseeAndReleasesBudget() {
        when(commissionRepository.findById(1L)).thenReturn(Optional.of(commission()));

        assertThat(service.decide(SALMA, 1L, new DecisionReqDto(false, "commande annulée")).reason())
                .isEqualTo("commande annulée");
        verify(budgetService).release(3L, new BigDecimal("50"));
    }

    @Test
    void decide_refuseWithoutReason_throwsConflict() {
        when(commissionRepository.findById(1L)).thenReturn(Optional.of(commission()));

        assertThatThrownBy(() -> service.decide(SALMA, 1L, new DecisionReqDto(false, " ")))
                .isInstanceOf(ConflictException.class);
        verifyNoInteractions(budgetService);
    }

    @Test
    void decide_otherAdvertiser_isForbidden() {
        when(commissionRepository.findById(1L)).thenReturn(Optional.of(commission()));

        assertThatThrownBy(() -> service.decide(KARIM, 1L, new DecisionReqDto(true, null)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void decide_alreadyDecided_throwsConflict() {
        Commission commission = commission();
        commission.setStatus(CommissionStatus.VALIDEE);
        when(commissionRepository.findById(1L)).thenReturn(Optional.of(commission));

        assertThatThrownBy(() -> service.decide(SALMA, 1L, new DecisionReqDto(false, "trop tard")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void decide_unknownCommission_throwsNotFound() {
        when(commissionRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.decide(SALMA, 9L, new DecisionReqDto(true, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------- métriques affiliate.commissions et affiliate.commissions.decisions ----------

    @Test
    void create_budgetReserved_isCountedWithItsModel() {
        CampaignInfo campaign = campaign("CPA_FIXED", "50", "ACTIVE");
        when(budgetService.reserve(campaign, new BigDecimal("50"))).thenReturn(true);

        service.create(campaign, participation(true), new BigDecimal("50"), 5L, null);

        assertThat(registry.counter("affiliate.commissions", "modele", "CPA").count()).isEqualTo(1);
    }

    @Test
    void create_budgetExhausted_isNotCounted() {
        CampaignInfo campaign = campaign("CPA_FIXED", "50", "ACTIVE");
        when(budgetService.reserve(campaign, new BigDecimal("50"))).thenReturn(false);

        service.create(campaign, participation(true), new BigDecimal("50"), 5L, null);

        assertThat(registry.counter("affiliate.commissions", "modele", "CPA").count()).isZero();
    }

    @Test
    void decide_validateAndRefuse_areCountedSeparately() {
        when(commissionRepository.findById(1L)).thenReturn(Optional.of(commission()));
        when(commissionRepository.findById(2L)).thenReturn(Optional.of(commission()));

        service.decide(SALMA, 1L, new DecisionReqDto(true, null));
        service.decide(SALMA, 2L, new DecisionReqDto(false, "commande annulée"));

        assertThat(registry.counter("affiliate.commissions.decisions", "decision", "validee").count()).isEqualTo(1);
        assertThat(registry.counter("affiliate.commissions.decisions", "decision", "refusee").count()).isEqualTo(1);
    }

    @Test
    void decide_otherAdvertiser_isNotCounted() {
        when(commissionRepository.findById(1L)).thenReturn(Optional.of(commission()));

        assertThatThrownBy(() -> service.decide(KARIM, 1L, new DecisionReqDto(true, null)))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(registry.counter("affiliate.commissions.decisions", "decision", "validee").count()).isZero();
    }
}