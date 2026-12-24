package ma.youcode.affiliatelink.offer.listener;

import ma.youcode.affiliatelink.offer.service.inter.CampaignService;
import ma.youcode.affiliatelink.profile.ProfileSuspended;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ProfileSuspendedListenerTest {

    @Mock
    private CampaignService campaignService;

    @InjectMocks
    private ProfileSuspendedListener listener;

    @Test
    void on_profileSuspended_pausesItsCampaigns() {
        listener.on(new ProfileSuspended(10L));

        verify(campaignService).pauseActiveForAdvertiser(10L);
    }
}
