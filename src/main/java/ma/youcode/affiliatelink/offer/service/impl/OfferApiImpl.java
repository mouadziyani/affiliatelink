package ma.youcode.affiliatelink.offer.service.impl;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.offer.CampaignInfo;
import ma.youcode.affiliatelink.offer.OfferApi;
import ma.youcode.affiliatelink.offer.entity.Campaign;
import ma.youcode.affiliatelink.offer.repository.CampaignRepository;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OfferApiImpl implements OfferApi {

    private final CampaignRepository campaignRepository;

    @Override
    @Transactional(readOnly = true)
    public CampaignInfo getCampaign(Long campaignId) {
        Campaign campaign = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new ResourceNotFoundException("Campaign not found"));
        return toInfo(campaign);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CampaignInfo> getCampaignsOfAdvertiser(Long advertiserId, Pageable pageable) {
        return campaignRepository.findByOfferAdvertiserId(advertiserId, pageable)
                .map(this::toInfo);
    }

    private CampaignInfo toInfo(Campaign c) {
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