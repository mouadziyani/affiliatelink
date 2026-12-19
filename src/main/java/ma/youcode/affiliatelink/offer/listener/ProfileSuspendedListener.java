package ma.youcode.affiliatelink.offer.listener;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.offer.service.inter.CampaignService;
import ma.youcode.affiliatelink.profile.ProfileSuspended;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProfileSuspendedListener {
    private final CampaignService campaignServices;

    @ApplicationModuleListener
    public void on(ProfileSuspended event) {
        campaignServices.pauseActiveForAdvertiser(event.profileId());
    }
}
