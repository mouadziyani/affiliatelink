package ma.youcode.affiliatelink.offer.listener;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.offer.service.inter.CampaignService;
import ma.youcode.affiliatelink.shared.events.BudgetEpuise;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

// US8 : budget épuisé dans affiliate -> la campagne passe en PAUSED
@Component
@RequiredArgsConstructor
public class BudgetEpuiseListener {
    private final CampaignService campaignService;

    @ApplicationModuleListener
    public void on(BudgetEpuise event) {
        campaignService.pauseForExhaustedBudget(event.campaignId());
    }
}