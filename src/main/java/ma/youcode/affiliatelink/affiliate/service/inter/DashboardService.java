package ma.youcode.affiliatelink.affiliate.service.inter;

import ma.youcode.affiliatelink.affiliate.dto.response.CampaignStatsDto;
import ma.youcode.affiliatelink.affiliate.dto.response.CommissionResDto;
import ma.youcode.affiliatelink.affiliate.dto.response.ParticipationStatsDto;
import ma.youcode.affiliatelink.security.CurrentUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface DashboardService {
    Page<ParticipationStatsDto> publisherStats(Long publisherId, Pageable pageable);
    Page<CampaignStatsDto> advertiserStats(Long advertiserId, Pageable pageable);
    CampaignStatsDto campaignStats(Long advertiserId, Long campaignId);
    Page<CommissionResDto> commissions(CurrentUser user, Pageable pageable);
}
