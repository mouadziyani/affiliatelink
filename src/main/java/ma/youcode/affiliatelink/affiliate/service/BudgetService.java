package ma.youcode.affiliatelink.affiliate.service;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.affiliate.entity.CampaignBudget;
import ma.youcode.affiliatelink.affiliate.repository.CampaignBudgetRepository;
import ma.youcode.affiliatelink.offer.CampaignInfo;
import ma.youcode.affiliatelink.shared.events.BudgetEpuise;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class BudgetService {

    private final CampaignBudgetRepository budgetRepository;
    private final ApplicationEventPublisher eventPublisher;

    // réserve "amount" sur le budget. Renvoie false si le budget ne suffit pas.
    @Transactional
    public boolean reserve(CampaignInfo campaign, BigDecimal amount) {

        // le verrou : une deuxième réservation simultanée attend la fin de celle-ci
        CampaignBudget budget = budgetRepository.findForUpdate(campaign.id())
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found"));

        if (budget.getRemaining().compareTo(amount) < 0) {
            return false;
        }
        budget.setEngaged(budget.getEngaged().add(amount));

        // plus assez pour une commission de plus -> on prévient offer
        if (budget.getRemaining().compareTo(campaign.payoutValue()) < 0) {
            eventPublisher.publishEvent(new BudgetEpuise(campaign.id()));
        }
        return true;
    }
    // une commission refusée rend son montant au budget
    @Transactional
    public void release(Long campaignId, BigDecimal amount) {
        CampaignBudget budget = budgetRepository.findForUpdate(campaignId)
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found"));
        budget.setEngaged(budget.getEngaged().subtract(amount));
    }
}