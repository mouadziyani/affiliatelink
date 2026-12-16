package ma.youcode.affiliatelink.offer;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface OfferApi {

    CampaignInfo getCampaign(Long campaignId);

    Page<CampaignInfo> getCampaignsOfAdvertiser(Long advertiserId, Pageable pageable);

}