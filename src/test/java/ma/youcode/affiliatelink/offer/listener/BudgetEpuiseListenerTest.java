package ma.youcode.affiliatelink.offer.listener;

import ma.youcode.affiliatelink.offer.service.inter.CampaignService;
import ma.youcode.affiliatelink.shared.events.BudgetEpuise;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class BudgetEpuiseListenerTest {

    @Mock
    private CampaignService campaignService;

    @InjectMocks
    private BudgetEpuiseListener listener;

    @Test
    void on_budgetEpuise_pausesTheCampaign() {
        listener.on(new BudgetEpuise(3L));

        verify(campaignService).pauseForExhaustedBudget(3L);
    }
}