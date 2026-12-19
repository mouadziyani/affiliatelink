package ma.youcode.affiliatelink.affiliate.listener;

import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.offer.CampaignStatusChanged;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CampaignStatusChangedListenerTest {

    @Mock
    private ParticipationRepository participationRepository;

    @InjectMocks
    private CampaignStatusChangedListener listener;

    @Test
    void on_campaignPaused_disablesItsLinks() {
        listener.on(new CampaignStatusChanged(3L, "PAUSED"));

        verify(participationRepository).updateActiveByCampaignId(3L, false);
    }

    @Test
    void on_campaignReactivated_enablesItsLinks() {
        listener.on(new CampaignStatusChanged(3L, "ACTIVE"));

        verify(participationRepository).updateActiveByCampaignId(3L, true);
    }
}