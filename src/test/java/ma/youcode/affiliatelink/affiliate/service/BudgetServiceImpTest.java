package ma.youcode.affiliatelink.affiliate.service;

import ma.youcode.affiliatelink.affiliate.entity.CampaignBudget;
import ma.youcode.affiliatelink.affiliate.repository.CampaignBudgetRepository;
import ma.youcode.affiliatelink.affiliate.service.impl.BudgetServiceImp;
import ma.youcode.affiliatelink.shared.events.BudgetEpuise;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.Optional;

import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.budget;
import static ma.youcode.affiliatelink.affiliate.service.AffiliateTestData.campaign;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BudgetServiceImpTest {

    @Mock
    private CampaignBudgetRepository budgetRepository;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private BudgetServiceImp service;

    @Test
    void reserve_enoughBudget_engagesAmount() {
        CampaignBudget budget = budget("1000", "0");
        when(budgetRepository.findForUpdate(3L)).thenReturn(Optional.of(budget));

        assertThat(service.reserve(campaign("CPA_FIXED", "400", "ACTIVE"), new BigDecimal("400"))).isTrue();
        assertThat(budget.getEngaged()).isEqualByComparingTo("400");
        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }

    @Test
    void reserve_lastPossibleCommission_publishesBudgetEpuise() {
        when(budgetRepository.findForUpdate(3L)).thenReturn(Optional.of(budget("1000", "400")));

        assertThat(service.reserve(campaign("CPA_FIXED", "400", "ACTIVE"), new BigDecimal("400"))).isTrue();
        verify(eventPublisher).publishEvent(new BudgetEpuise(3L));
    }

    @Test
    void reserve_notEnoughBudget_refusesAndEngagesNothing() {
        CampaignBudget budget = budget("1000", "800");
        when(budgetRepository.findForUpdate(3L)).thenReturn(Optional.of(budget));

        assertThat(service.reserve(campaign("CPA_FIXED", "400", "ACTIVE"), new BigDecimal("400"))).isFalse();
        assertThat(budget.getEngaged()).isEqualByComparingTo("800");
    }

    @Test
    void reserve_noBudgetRow_throwsNotFound() {
        when(budgetRepository.findForUpdate(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reserve(campaign("CPC", "2", "ACTIVE"), BigDecimal.ONE))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void release_refusedCommission_givesAmountBack() {
        CampaignBudget budget = budget("1000", "100");
        when(budgetRepository.findForUpdate(3L)).thenReturn(Optional.of(budget));

        service.release(3L, new BigDecimal("50"));

        assertThat(budget.getRemaining()).isEqualByComparingTo("950");
    }

    @Test
    void release_noBudgetRow_throwsNotFound() {
        when(budgetRepository.findForUpdate(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.release(3L, BigDecimal.ONE)).isInstanceOf(ResourceNotFoundException.class);
    }
}
