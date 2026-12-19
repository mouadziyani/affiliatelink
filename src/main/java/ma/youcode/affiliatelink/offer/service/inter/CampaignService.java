package ma.youcode.affiliatelink.offer.service.inter;

import ma.youcode.affiliatelink.offer.dto.request.CampaignReqDto;
import ma.youcode.affiliatelink.offer.dto.response.CampaignResDto;
import ma.youcode.affiliatelink.offer.enums.CampaignStatus;

import java.util.List;

public interface CampaignService {
    CampaignResDto create(Long offerId, Long advertiserId, CampaignReqDto dto);
    void changeStatus(Long id, Long advertiserId, CampaignStatus status);
    List<CampaignResDto> getActive();
    List<CampaignResDto> getByStatus(CampaignStatus status);
    List<CampaignResDto> getByOffer(Long offerId);
    void pauseActiveForAdvertiser(Long advertiserId);
    // US8 : budget épuisé -> la campagne passe en PAUSED
    void pauseForExhaustedBudget(Long campaignId);
}