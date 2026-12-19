package ma.youcode.affiliatelink.affiliate.controller;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.affiliate.dto.response.CampaignStatsDto;
import ma.youcode.affiliatelink.affiliate.dto.response.ParticipationStatsDto;
import ma.youcode.affiliatelink.affiliate.service.inter.DashboardService;
import ma.youcode.affiliatelink.security.CurrentUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    // publisher : ses participations
    @GetMapping("/api/participations/stats")
    public Page<ParticipationStatsDto> publisherStats(@AuthenticationPrincipal CurrentUser user,
                                                      @RequestParam(defaultValue = "0") int page,
                                                      @RequestParam(defaultValue = "10") int size) {
        return dashboardService.publisherStats(user.profileId(), PageRequest.of(page, size));
    }

    // advertiser : toutes ses campagnes
    @GetMapping("/api/campaigns/stats")
    public Page<CampaignStatsDto> advertiserStats(@AuthenticationPrincipal CurrentUser user,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        return dashboardService.advertiserStats(user.profileId(), PageRequest.of(page, size));
    }

    // advertiser : une seule campagne
    @GetMapping("/api/campaigns/{campaignId}/stats")
    public CampaignStatsDto campaignStats(@AuthenticationPrincipal CurrentUser user,
                                          @PathVariable Long campaignId) {
        return dashboardService.campaignStats(user.profileId(), campaignId);
    }
}