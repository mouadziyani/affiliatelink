package ma.youcode.affiliatelink.affiliate.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.config.AffiliateProperties;
import ma.youcode.affiliatelink.affiliate.entity.Click;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.affiliate.repository.ClickRepository;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.affiliate.service.IpHasher;
import ma.youcode.affiliatelink.affiliate.service.inter.CommissionService;
import ma.youcode.affiliatelink.affiliate.service.inter.TrackingService;
import ma.youcode.affiliatelink.offer.CampaignInfo;
import ma.youcode.affiliatelink.offer.OfferApi;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import ma.youcode.affiliatelink.shared.metrics.AffiliateMetrics;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import io.micrometer.observation.annotation.Observed;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class TrackingServiceImp implements TrackingService {

    private final ParticipationRepository participationRepository;
    private final ClickRepository clickRepository;
    private final OfferApi offerApi;
    private final IpHasher ipHasher;
    private final CommissionService commissionService;
    private final AffiliateProperties properties;
    private final AffiliateMetrics metrics;

    // enregistre le clic et renvoie l'URL de la marque
    @Override
    @Transactional
    @Observed(name = "affiliate.click", contextualName = "enregistrer-clic")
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

        // un seul clic facturable par IP pendant billableClickInterval (10 min par défaut)
        String ipHash = ipHasher.hash(ip);
        boolean alreadyBilled = clickRepository.existsByParticipationIdAndIpHashAndBillableTrueAndCreatedAtAfter(
                participation.getId(), ipHash, LocalDateTime.now().minus(properties.billableClickInterval()));

        // on enregistre le clic (son id UUID est transmis à la marque)
        Click click = new Click();
        click.setParticipationId(participation.getId());
        click.setCampaignId(campaign.id());
        click.setIpHash(ipHash);
        click.setBillable(!alreadyBilled);
        Click saved = clickRepository.save(click);

        // métrique affiliate.clics, avec le tag facturable true / false
        metrics.click(saved.isBillable());

        // CPC : chaque clic facturable crée une commission
        if (saved.isBillable() && campaign.payoutModel().equals("CPC")) {
            commissionService.create(campaign, participation, campaign.payoutValue(), null, saved.getId());
        }
        log.debug("Click recorded on participation {} (billable={})", participation.getId(), !alreadyBilled);

        String separator = campaign.landingUrl().contains("?") ? "&" : "?";
        return campaign.landingUrl() + separator + "aff_click_id=" + saved.getId();
    }
}