package ma.youcode.affiliatelink.offer.service;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.offer.CampaignInfo;
import ma.youcode.affiliatelink.offer.OfferApi;
import ma.youcode.affiliatelink.offer.entity.Campaign;
import ma.youcode.affiliatelink.offer.repository.CampaignRepository;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OfferApiImpl implements OfferApi {

    private final CampaignRepository campaignRepository;

    @Override
    @Transactional(readOnly = true)
    public CampaignInfo getCampaign(Long campaignId) {
        Campaign c = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new ResourceNotFoundException("Campaign not found"));

        return new CampaignInfo(
                c.getId(),
                c.getOffer().getAdvertiserId(),
                c.getOffer().getLandingUrl(),
                c.getStatus().name(),
                c.getPayoutModel().name(),
                c.getPayoutValue(),
                c.getBudget()
        );
    }
}