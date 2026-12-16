package ma.youcode.affiliatelink.affiliate.service;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.affiliate.entity.Click;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.affiliate.repository.ClickRepository;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.offer.CampaignInfo;
import ma.youcode.affiliatelink.offer.OfferApi;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class TrackingService {

    private final ParticipationRepository participationRepository;
    private final ClickRepository clickRepository;
    private final OfferApi offerApi;
    private final IpHasher ipHasher;
    private final CommissionService commissionService;
    //    save click + send link
    @Transactional
    public String click(String code, String ip) {
        Participation participation = participationRepository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Link not found"));
        if (!participation.isActive()) {
            throw new ResourceNotFoundException("Link not found");
        }
        CampaignInfo campaign = offerApi.getCampaign(participation.getCampaignId());
        if (!campaign.isActive()) {
            throw new ResourceNotFoundException("Link not found");
        }

        //  1 click every 10 min
        String ipHash = ipHasher.hash(ip);
        boolean alreadyBilled = clickRepository.existsByParticipationIdAndIpHashAndBillableTrueAndCreatedAtAfter(
                participation.getId(), ipHash, LocalDateTime.now().minusMinutes(10));

        // save click + UUID
        Click click = new Click();
        click.setParticipationId(participation.getId());
        click.setCampaignId(campaign.id());
        click.setIpHash(ipHash);
        click.setBillable(!alreadyBilled);
        Click saved = clickRepository.save(click);

        //. link offer
        String separator = campaign.landingUrl().contains("?") ? "&" : "?";
        if (saved.isBillable() && campaign.payoutModel().equals("CPC")) {
            commissionService.create(campaign, participation, campaign.payoutValue(), null, saved.getId());
        }
        return campaign.landingUrl() + separator + "aff_click_id=" + saved.getId();
    }
}