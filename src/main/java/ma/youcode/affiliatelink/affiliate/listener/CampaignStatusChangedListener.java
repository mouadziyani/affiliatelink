package ma.youcode.affiliatelink.affiliate.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.offer.CampaignStatusChanged;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

// US8 : campagne en pause ou terminée -> ses liens ne redirigent plus.
// Les commissions passées ne sont pas touchées : elles restent visibles.
@Slf4j
@Component
@RequiredArgsConstructor
public class CampaignStatusChangedListener {
    private final ParticipationRepository participationRepository;

    @ApplicationModuleListener
    public void on(CampaignStatusChanged event) {
        int updated = participationRepository.updateActiveByCampaignId(event.campaignId(), event.isActive());
        log.info("Campaign {} is {}: {} participation(s) updated", event.campaignId(), event.status(), updated);
    }
}